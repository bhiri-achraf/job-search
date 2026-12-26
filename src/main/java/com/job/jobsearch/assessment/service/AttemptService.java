package com.job.jobsearch.assessment.service;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.assessment.dto.*;
import com.job.jobsearch.assessment.entity.*;
import com.job.jobsearch.assessment.repository.AssessmentAttemptRepository;
import com.job.jobsearch.assessment.repository.AttemptAnswerRepository;
import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.ConflictException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.notification.entity.NotificationType;
import com.job.jobsearch.notification.service.NotificationService;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

// GUIDE stage 7: a candidate takes the job's test, the recruiter grades what can't be graded automatically
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AttemptService {

    // An answer sent just before the deadline can arrive a little late on a slow connection.
    // The page waits up to 10 seconds for it (MAX_WAIT in attempt.component.ts), so we do too.
    static final Duration GRACE = Duration.ofSeconds(10);

    private final AssessmentAttemptRepository attemptRepository;
    private final AttemptAnswerRepository answerRepository;
    private final ApplicationRepository applicationRepository;
    private final CompanyAccess companyAccess;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    // ---------- candidate ----------

    // POST /api/me/applications/{id}/attempt
    @Transactional
    public CandidateAttemptResponse start(Long userId, Long applicationId) {
        ApplicationEntity application = applicationRepository.findByIdAndCandidateUserId(applicationId, userId)
                .orElseThrow(() -> new NotFoundException("Application not found"));
        if (application.getStatus() != ApplicationStatus.ASSESSMENT) {
            throw new ConflictException("No test is waiting for this application");
        }
        AssessmentEntity assessment = application.getJob().getAssessment();
        if (assessment == null) {
            throw new ConflictException("This job has no assessment");
        }
        // once per application (and the UNIQUE(application_id) catches two clicks at the same time)
        if (attemptRepository.findByApplicationId(applicationId).isPresent()) {
            throw new ConflictException("You already started this test");
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        AssessmentAttemptEntity attempt = new AssessmentAttemptEntity();
        attempt.setApplication(application);
        attempt.setAssessment(assessment);
        attempt.setStartedAt(now);
        attempt.setDeadlineAt(now.plus(assessment.getDurationMinutes(), ChronoUnit.MINUTES));  // the timer is the server's
        attempt.setMaxScore(AssessmentResponse.maxScore(assessment));                           // copied: snapshot
        attemptRepository.save(attempt);
        return candidateView(attempt, List.of());
    }

    // GET /api/me/attempts/{id}
    public CandidateAttemptResponse getMine(Long userId, Long attemptId) {
        AssessmentAttemptEntity attempt = findMineOrThrow(userId, attemptId);
        return candidateView(attempt, answerRepository.findByAttemptId(attemptId));
    }

    // PUT /api/me/attempts/{id}/answers/{questionId}: saved one question at a time, so nothing is lost
    @Transactional
    public void saveAnswer(Long userId, Long attemptId, Long questionId, AnswerRequest request) {
        AssessmentAttemptEntity attempt = findMineOrThrow(userId, attemptId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new ConflictException("This test is already submitted");
        }
        if (!Instant.now().isBefore(attempt.getDeadlineAt().plus(GRACE))) {
            throw new ConflictException("Time is up");
        }
        AssessmentQuestionEntity question = questionOf(attempt, questionId);
        AttemptAnswerEntity answer = answerRepository.findByAttemptIdAndQuestionId(attemptId, questionId)
                .orElseGet(() -> {
                    AttemptAnswerEntity a = new AttemptAnswerEntity();
                    a.setAttempt(attempt);
                    a.setQuestion(question);
                    return a;
                });
        if (AssessmentService.isChoice(question.getType())) {
            List<Long> ids = request.optionIds() == null ? List.of() : request.optionIds();
            Map<Long, QuestionOptionEntity> options = question.getOptions().stream()
                    .collect(Collectors.toMap(QuestionOptionEntity::getId, Function.identity()));
            if (!options.keySet().containsAll(ids)) {
                throw new BadRequestException("Unknown option for this question");
            }
            if (question.getType() == QuestionType.SINGLE_CHOICE && new HashSet<>(ids).size() > 1) {
                throw new BadRequestException("Pick only one option");
            }
            answer.getSelectedOptions().clear();
            ids.forEach(id -> answer.getSelectedOptions().add(options.get(id)));
        } else {
            answer.setTextAnswer(request.textAnswer());
        }
        answerRepository.save(answer);
    }

    // POST /api/me/attempts/{id}/submit
    @Transactional
    public CandidateAttemptResponse submit(Long userId, Long attemptId) {
        AssessmentAttemptEntity attempt = findMineOrThrow(userId, attemptId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new ConflictException("This test is already submitted");
        }
        finish(attempt);
        return candidateView(attempt, answerRepository.findByAttemptId(attemptId));
    }

    // the @Scheduled job (AttemptExpiryJob): one transaction per attempt, so one failure doesn't stop the others
    @Transactional
    public void expire(Long attemptId) {
        AssessmentAttemptEntity attempt = attemptRepository.findById(attemptId).orElse(null);
        if (attempt == null || attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            return;                                        // submitted in the meantime
        }
        if (answerRepository.findByAttemptId(attemptId).isEmpty()) {
            attempt.setStatus(AttemptStatus.EXPIRED);      // opened, never answered anything
            return;
        }
        finish(attempt);                                   // what was saved before the deadline counts
    }

    // ---------- recruiter ----------

    // GET /api/attempts/{id}: with the correct options
    public AttemptReviewResponse review(Long userId, Long attemptId) {
        AssessmentAttemptEntity attempt = findForRecruiterOrThrow(userId, attemptId);
        return reviewView(attempt, answerRepository.findByAttemptId(attemptId));
    }

    // PUT /api/attempts/{id}/answers/{questionId}/grade   {points}
    @Transactional
    public AttemptReviewResponse grade(Long userId, Long attemptId, Long questionId, GradeRequest request) {
        AssessmentAttemptEntity attempt = findForRecruiterOrThrow(userId, attemptId);
        if (attempt.getStatus() != AttemptStatus.SUBMITTED && attempt.getStatus() != AttemptStatus.GRADED) {
            throw new ConflictException("Only a submitted test can be graded");
        }
        AssessmentQuestionEntity question = questionOf(attempt, questionId);
        if (AssessmentService.isChoice(question.getType())) {
            throw new ConflictException("Choice questions are graded automatically");
        }
        if (request.points().compareTo(question.getPoints()) > 0) {
            throw new BadRequestException("At most " + question.getPoints().stripTrailingZeros().toPlainString() + " points");
        }
        List<AttemptAnswerEntity> answers = answerRepository.findByAttemptId(attemptId);
        AttemptAnswerEntity answer = answers.stream()
                .filter(a -> a.getQuestion().getId().equals(questionId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Answer not found"));
        answer.setPointsAwarded(request.points());

        attempt.setManualScore(answers.stream().filter(a -> !AssessmentService.isChoice(a.getQuestion().getType()))
                .map(a -> a.getPointsAwarded() == null ? BigDecimal.ZERO : a.getPointsAwarded())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        // the last answer graded closes the attempt
        if (answers.stream().noneMatch(AttemptService::needsGrading)) {
            close(attempt, userId);
        }
        return reviewView(attempt, answers);
    }

    // for the application detail pages: the job's test and this application's attempt, if any
    public AttemptSummary summaryFor(ApplicationEntity application) {
        AssessmentEntity assessment = application.getJob().getAssessment();
        Optional<AssessmentAttemptEntity> attempt = attemptRepository.findByApplicationId(application.getId());
        if (assessment == null && attempt.isEmpty()) {
            return null;
        }
        AssessmentEntity a = attempt.map(AssessmentAttemptEntity::getAssessment).orElse(assessment);
        return new AttemptSummary(a.getId(), a.getTitle(), a.getDurationMinutes(), a.getQuestions().size(),
                attempt.map(AssessmentAttemptEntity::getId).orElse(null),
                attempt.map(AssessmentAttemptEntity::getStatus).orElse(null),
                attempt.map(AssessmentAttemptEntity::getDeadlineAt).orElse(null),
                attempt.map(AssessmentAttemptEntity::getSubmittedAt).orElse(null),
                attempt.map(AssessmentAttemptEntity::getTotalScore).orElse(null),
                attempt.map(AssessmentAttemptEntity::getMaxScore).orElse(AssessmentResponse.maxScore(a)),
                attempt.map(AssessmentAttemptEntity::getPassed).orElse(null));
    }

    // ---------- grading ----------

    // submit (by the candidate or the expiry job): auto-grade the choice questions, close it if nothing is manual
    private void finish(AssessmentAttemptEntity attempt) {
        Map<Long, AttemptAnswerEntity> byQuestion = answerRepository.findByAttemptId(attempt.getId()).stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), Function.identity()));
        BigDecimal auto = BigDecimal.ZERO;
        for (AssessmentQuestionEntity q : attempt.getAssessment().getQuestions()) {
            AttemptAnswerEntity answer = byQuestion.get(q.getId());
            if (answer == null) {                          // a row per question: unanswered = 0, nothing to grade
                answer = new AttemptAnswerEntity();
                answer.setAttempt(attempt);
                answer.setQuestion(q);
                answer.setPointsAwarded(BigDecimal.ZERO);
                answerRepository.save(answer);
                continue;
            }
            if (AssessmentService.isChoice(q.getType())) {
                // exact set equality: all the correct options and nothing else = full points, otherwise 0
                Set<Long> correct = q.getOptions().stream().filter(QuestionOptionEntity::isCorrect)
                        .map(QuestionOptionEntity::getId).collect(Collectors.toSet());
                Set<Long> picked = answer.getSelectedOptions().stream()
                        .map(QuestionOptionEntity::getId).collect(Collectors.toSet());
                answer.setPointsAwarded(correct.equals(picked) ? q.getPoints() : BigDecimal.ZERO);
                auto = auto.add(answer.getPointsAwarded());
            } else if (answer.getTextAnswer() == null || answer.getTextAnswer().isBlank()) {
                answer.setPointsAwarded(BigDecimal.ZERO);  // empty text: nothing for a human to read
            }
            byQuestion.put(q.getId(), answer);
        }
        attempt.setAutoScore(auto);
        attempt.setSubmittedAt(Instant.now());
        attempt.setStatus(AttemptStatus.SUBMITTED);
        boolean manualLeft = byQuestion.values().stream().anyMatch(AttemptService::needsGrading);
        if (!manualLeft) {
            attempt.setManualScore(BigDecimal.ZERO);
            close(attempt, null);
        }
        ApplicationEntity application = attempt.getApplication();
        notificationService.notifyCompany(application.getJob().getCompany().getId(), NotificationType.ASSESSMENT_SUBMITTED,
                application.getCandidate().getFullName() + " submitted the test for " + application.getJob().getTitle()
                        + (manualLeft ? " (answers to grade)" : ""),
                "/employer/applications/" + application.getId());
    }

    private void close(AssessmentAttemptEntity attempt, Long gradedBy) {
        BigDecimal total = nz(attempt.getAutoScore()).add(nz(attempt.getManualScore()));
        attempt.setTotalScore(total);
        // passed = total >= max * pass% / 100   (multiplied out: no rounding problem)
        BigDecimal needed = attempt.getMaxScore().multiply(attempt.getAssessment().getPassPercent());
        attempt.setPassed(total.multiply(BigDecimal.valueOf(100)).compareTo(needed) >= 0);
        attempt.setStatus(AttemptStatus.GRADED);
        attempt.setGradedAt(Instant.now());
        attempt.setGradedBy(gradedBy == null ? null : userRepository.getReferenceById(gradedBy));
    }

    private static boolean needsGrading(AttemptAnswerEntity a) {
        return !AssessmentService.isChoice(a.getQuestion().getType()) && a.getPointsAwarded() == null;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    // ---------- views ----------

    private CandidateAttemptResponse candidateView(AssessmentAttemptEntity attempt, List<AttemptAnswerEntity> answers) {
        Map<Long, AttemptAnswerEntity> byQuestion = answers.stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), Function.identity()));
        AssessmentEntity assessment = attempt.getAssessment();
        List<CandidateAttemptResponse.Question> questions = assessment.getQuestions().stream().map(q -> {
            AttemptAnswerEntity a = byQuestion.get(q.getId());
            return new CandidateAttemptResponse.Question(q.getId(), q.getPosition(), q.getType(), q.getPrompt(),
                    q.getPoints(), q.getCodeLanguage(), q.getStarterCode(),
                    q.getOptions().stream().map(o -> new CandidateAttemptResponse.Option(o.getId(), o.getLabel())).toList(),
                    a == null ? List.of() : a.getSelectedOptions().stream().map(QuestionOptionEntity::getId).sorted().toList(),
                    a == null ? null : a.getTextAnswer());
        }).toList();
        boolean graded = attempt.getStatus() == AttemptStatus.GRADED;
        return new CandidateAttemptResponse(attempt.getId(), attempt.getApplication().getId(), assessment.getTitle(),
                assessment.getInstructions(), attempt.getStatus(), attempt.getStartedAt(), attempt.getDeadlineAt(),
                attempt.getSubmittedAt(), Instant.now(), attempt.getMaxScore(),
                graded ? attempt.getTotalScore() : null, graded ? attempt.getPassed() : null, questions);
    }

    private AttemptReviewResponse reviewView(AssessmentAttemptEntity attempt, List<AttemptAnswerEntity> answers) {
        Map<Long, AttemptAnswerEntity> byQuestion = answers.stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), Function.identity()));
        AssessmentEntity assessment = attempt.getAssessment();
        List<AttemptReviewResponse.Answer> rows = assessment.getQuestions().stream().map(q -> {
            AttemptAnswerEntity a = byQuestion.get(q.getId());
            Set<Long> picked = a == null ? Set.of()
                    : a.getSelectedOptions().stream().map(QuestionOptionEntity::getId).collect(Collectors.toSet());
            return new AttemptReviewResponse.Answer(q.getId(), q.getPosition(), q.getType(), q.getPrompt(), q.getPoints(),
                    q.getOptions().stream().map(o -> new AttemptReviewResponse.Option(o.getId(), o.getLabel(),
                            o.isCorrect(), picked.contains(o.getId()))).toList(),
                    a == null ? null : a.getTextAnswer(),
                    a == null ? null : a.getPointsAwarded(),
                    a != null && attempt.getStatus() != AttemptStatus.IN_PROGRESS && needsGrading(a));
        }).toList();
        return new AttemptReviewResponse(attempt.getId(), attempt.getApplication().getId(), assessment.getTitle(),
                attempt.getStatus(), attempt.getStartedAt(), attempt.getDeadlineAt(), attempt.getSubmittedAt(),
                attempt.getMaxScore(), attempt.getAutoScore(), attempt.getManualScore(), attempt.getTotalScore(),
                assessment.getPassPercent(), attempt.getPassed(),
                attempt.getGradedBy() == null ? null : attempt.getGradedBy().getEmail(),
                attempt.getGradedAt(), rows);
    }

    // ---------- lookups ----------

    private AssessmentQuestionEntity questionOf(AssessmentAttemptEntity attempt, Long questionId) {
        return attempt.getAssessment().getQuestions().stream()
                .filter(q -> q.getId().equals(questionId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Question not found"));
    }

    private AssessmentAttemptEntity findMineOrThrow(Long userId, Long attemptId) {
        return attemptRepository.findByIdAndApplicationCandidateUserId(attemptId, userId)
                .orElseThrow(() -> new NotFoundException("Attempt not found"));
    }

    private AssessmentAttemptEntity findForRecruiterOrThrow(Long userId, Long attemptId) {
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        return attemptRepository.findByIdAndApplicationJobCompanyId(attemptId, companyId)
                .orElseThrow(() -> new NotFoundException("Attempt not found"));
    }
}
