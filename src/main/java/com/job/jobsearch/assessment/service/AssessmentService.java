package com.job.jobsearch.assessment.service;

import com.job.jobsearch.assessment.dto.AssessmentRequest;
import com.job.jobsearch.assessment.dto.AssessmentResponse;
import com.job.jobsearch.assessment.dto.AssessmentSummaryResponse;
import com.job.jobsearch.assessment.entity.AssessmentEntity;
import com.job.jobsearch.assessment.entity.AssessmentQuestionEntity;
import com.job.jobsearch.assessment.entity.QuestionOptionEntity;
import com.job.jobsearch.assessment.entity.QuestionType;
import com.job.jobsearch.assessment.repository.AssessmentAttemptRepository;
import com.job.jobsearch.assessment.repository.AssessmentRepository;
import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.ConflictException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// GUIDE stage 6: the employer builds tests. Every call is limited to the employer's company.
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentAttemptRepository attemptRepository;
    private final CompanyAccess companyAccess;
    private final UserRepository userRepository;

    public List<AssessmentSummaryResponse> findMine(Long userId) {
        Long companyId = companyId(userId);
        Map<Long, Long> attempts = new HashMap<>();
        for (Object[] row : attemptRepository.countPerAssessment(companyId)) {
            attempts.put((Long) row[0], (Long) row[1]);
        }
        return assessmentRepository.findByCompanyIdAndArchivedFalseOrderByCreatedAtDesc(companyId).stream()
                .map(a -> new AssessmentSummaryResponse(a.getId(), a.getTitle(), a.getDurationMinutes(),
                        a.getPassPercent(), a.getQuestions().size(), AssessmentResponse.maxScore(a),
                        attempts.getOrDefault(a.getId(), 0L), a.getCreatedAt()))
                .toList();
    }

    public AssessmentResponse get(Long userId, Long id) {
        AssessmentEntity a = findMineOrThrow(userId, id);
        return AssessmentResponse.from(a, attemptRepository.countByAssessmentId(id));
    }

    @Transactional
    public AssessmentResponse create(Long userId, AssessmentRequest request) {
        validate(request);
        CompanyMemberEntity member = companyAccess.membershipOf(userId);
        AssessmentEntity a = new AssessmentEntity();
        a.setCompany(member.getCompany());
        a.setCreatedBy(userRepository.getReferenceById(userId));
        fill(a, request);
        assessmentRepository.save(a);              // cascade: questions and options too
        return AssessmentResponse.from(a, 0);
    }

    @Transactional
    public AssessmentResponse update(Long userId, Long id, AssessmentRequest request) {
        AssessmentEntity a = findMineOrThrow(userId, id);
        // snapshot rule (GUIDE A3.4): an attempt points to these questions, they must not change under it
        if (attemptRepository.existsByAssessmentId(id)) {
            throw new ConflictException("Candidates already took this test: duplicate it to make changes");
        }
        validate(request);
        fill(a, request);                          // dirty checking + orphanRemoval for the old questions
        return AssessmentResponse.from(a, 0);
    }

    // "Java basics (copy)": a new test with the same questions, free to edit
    @Transactional
    public AssessmentResponse duplicate(Long userId, Long id) {
        AssessmentEntity source = findMineOrThrow(userId, id);
        AssessmentEntity copy = new AssessmentEntity();
        copy.setCompany(source.getCompany());
        copy.setCreatedBy(userRepository.getReferenceById(userId));
        String title = source.getTitle() + " (copy)";
        copy.setTitle(title.length() > 200 ? title.substring(0, 200) : title);
        copy.setInstructions(source.getInstructions());
        copy.setDurationMinutes(source.getDurationMinutes());
        copy.setPassPercent(source.getPassPercent());
        for (AssessmentQuestionEntity q : source.getQuestions()) {
            AssessmentQuestionEntity nq = new AssessmentQuestionEntity();
            nq.setAssessment(copy);
            nq.setPosition(q.getPosition());
            nq.setType(q.getType());
            nq.setPrompt(q.getPrompt());
            nq.setPoints(q.getPoints());
            nq.setCodeLanguage(q.getCodeLanguage());
            nq.setStarterCode(q.getStarterCode());
            for (QuestionOptionEntity o : q.getOptions()) {
                QuestionOptionEntity no = new QuestionOptionEntity();
                no.setQuestion(nq);
                no.setPosition(o.getPosition());
                no.setLabel(o.getLabel());
                no.setCorrect(o.isCorrect());
                nq.getOptions().add(no);
            }
            copy.getQuestions().add(nq);
        }
        assessmentRepository.save(copy);
        return AssessmentResponse.from(copy, 0);
    }

    // soft delete: attempts and jobs may still point to it (FK RESTRICT on attempts)
    @Transactional
    public void archive(Long userId, Long id) {
        findMineOrThrow(userId, id).setArchived(true);
    }

    // for JobService: the test a job uses must be one of MY company's, not archived
    public AssessmentEntity usableOrThrow(Long companyId, Long assessmentId) {
        return assessmentRepository.findByIdAndCompanyId(assessmentId, companyId)
                .filter(a -> !a.isArchived())
                .orElseThrow(() -> new BadRequestException("Unknown assessment"));
    }

    private void fill(AssessmentEntity a, AssessmentRequest request) {
        a.setTitle(request.title().trim());
        a.setInstructions(trimOrNull(request.instructions()));
        a.setDurationMinutes(request.durationMinutes());
        a.setPassPercent(request.passPercent());
        a.getQuestions().clear();
        int position = 1;
        for (AssessmentRequest.QuestionRequest qr : request.questions()) {
            AssessmentQuestionEntity q = new AssessmentQuestionEntity();
            q.setAssessment(a);
            q.setPosition(position++);   // (assessment_id, position) is DEFERRABLE: checked at commit, so this works
            q.setType(qr.type());
            q.setPrompt(qr.prompt().trim());
            q.setPoints(qr.points());
            boolean coding = qr.type() == QuestionType.CODING;
            q.setCodeLanguage(coding ? trimOrNull(qr.codeLanguage()) : null);
            q.setStarterCode(coding ? qr.starterCode() : null);
            int optionPosition = 1;
            if (isChoice(qr.type())) {
                for (AssessmentRequest.OptionRequest or : qr.options()) {
                    QuestionOptionEntity o = new QuestionOptionEntity();
                    o.setQuestion(q);
                    o.setPosition(optionPosition++);
                    o.setLabel(or.label().trim());
                    o.setCorrect(or.correct());
                    q.getOptions().add(o);
                }
            }
            a.getQuestions().add(q);
        }
    }

    // GUIDE stage 6: the rules between fields, with the question number in the message
    private static void validate(AssessmentRequest request) {
        int n = 1;
        for (AssessmentRequest.QuestionRequest q : request.questions()) {
            long correct = q.options().stream().filter(AssessmentRequest.OptionRequest::correct).count();
            String where = "Question " + n + ": ";
            switch (q.type()) {
                case SINGLE_CHOICE -> {
                    if (q.options().size() < 2) throw new BadRequestException(where + "a single-choice question needs at least 2 options");
                    if (correct != 1) throw new BadRequestException(where + "a single-choice question needs exactly one correct option");
                }
                case MULTIPLE_CHOICE -> {
                    if (q.options().size() < 2) throw new BadRequestException(where + "a multiple-choice question needs at least 2 options");
                    if (correct < 1) throw new BadRequestException(where + "a multiple-choice question needs at least one correct option");
                }
                case TEXT, CODING -> {
                    if (!q.options().isEmpty()) throw new BadRequestException(where + "a " + q.type().name().toLowerCase() + " question has no options");
                }
            }
            n++;
        }
    }

    static boolean isChoice(QuestionType type) {
        return type == QuestionType.SINGLE_CHOICE || type == QuestionType.MULTIPLE_CHOICE;
    }

    private Long companyId(Long userId) {
        return companyAccess.membershipOf(userId).getCompany().getId();
    }

    private AssessmentEntity findMineOrThrow(Long userId, Long id) {
        return assessmentRepository.findByIdAndCompanyId(id, companyId(userId))
                .orElseThrow(() -> new NotFoundException("Assessment not found"));
    }

    private static String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
