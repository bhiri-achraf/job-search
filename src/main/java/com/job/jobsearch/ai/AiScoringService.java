package com.job.jobsearch.ai;

import com.job.jobsearch.application.entity.AiStatus;
import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.candidate.entity.CvDocumentEntity;
import com.job.jobsearch.candidate.repository.CandidateSkillRepository;
import com.job.jobsearch.candidate.repository.CvDocumentRepository;
import com.job.jobsearch.candidate.repository.EducationRepository;
import com.job.jobsearch.candidate.repository.ExperienceRepository;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.repository.JobSkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// The database side of the worker, in SHORT transactions: read the input, then (after the slow
// scorer call, outside any transaction) save the result or count a failure.
@Service
@RequiredArgsConstructor
public class AiScoringService {

    public static final int MAX_ATTEMPTS = 3;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final ApplicationRepository applicationRepository;
    private final CvDocumentRepository cvDocumentRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final ExperienceRepository experienceRepository;
    private final EducationRepository educationRepository;
    private final JobSkillRepository jobSkillRepository;

    public List<Long> pendingIds() {
        return applicationRepository.findTop10ByAiStatusOrderByIdAsc(AiStatus.PENDING).stream()
                .map(ApplicationEntity::getId).toList();
    }

    // empty = nothing to score (no CV text): the application is marked SKIPPED
    @Transactional
    public Optional<ScoringInput> prepare(Long applicationId) {
        ApplicationEntity a = applicationRepository.findById(applicationId).orElse(null);
        if (a == null || a.getAiStatus() != AiStatus.PENDING) {
            return Optional.empty();
        }
        String cvText = cvDocumentRepository.findByFileId(a.getCvFile().getId())
                .map(CvDocumentEntity::getExtractedText).orElse(null);
        if (cvText == null || cvText.isBlank()) {
            a.setAiStatus(AiStatus.SKIPPED);       // a scanned PDF, a deleted CV...: a human reads it
            return Optional.empty();
        }
        JobEntity job = a.getJob();
        Long candidateId = a.getCandidate().getUserId();
        LocalDate today = LocalDate.now();
        return Optional.of(new ScoringInput(
                job.getTitle(), job.getDescription(),
                job.getExperienceLevel() == null ? null : job.getExperienceLevel().name(),
                jobSkillRepository.findByJobIdOrderBySkillNameAsc(job.getId()).stream()
                        .map(js -> new ScoringInput.JobSkill(js.getSkill().getName(), js.isRequired())).toList(),
                cvText,
                a.getCandidate().getHeadline(),
                candidateSkillRepository.findByCandidateUserIdOrderBySkillNameAsc(candidateId).stream()
                        .map(cs -> cs.getSkill().getName()).toList(),
                experienceRepository.findByCandidateUserIdOrderByStartDateDesc(candidateId).stream()
                        .map(e -> new ScoringInput.Experience(e.getJobTitle(), e.getCompanyName(),
                                ChronoUnit.MONTHS.between(e.getStartDate(), e.getEndDate() == null ? today : e.getEndDate()) / 12.0))
                        .toList(),
                educationRepository.findByCandidateUserIdOrderByStartDateDesc(candidateId).stream()
                        .map(ed -> Stream.of(ed.getDegree(), ed.getFieldOfStudy(), ed.getInstitution())
                                .filter(Objects::nonNull).collect(Collectors.joining(", ")))
                        .toList()));
    }

    @Transactional
    public void save(Long applicationId, ScoringResult r) {
        applicationRepository.findById(applicationId).ifPresent(a -> {
            Map<String, Object> breakdown = new LinkedHashMap<>();
            breakdown.put("score", r.score());
            breakdown.put("skills", r.skills());
            breakdown.put("experience", r.experience());
            breakdown.put("education", r.education());
            breakdown.put("strengths", r.strengths());
            breakdown.put("gaps", r.gaps());
            breakdown.put("scorer", r.scorer());
            a.setAiScore(BigDecimal.valueOf(Math.clamp(r.score(), 0, 100)));
            a.setAiBreakdown(JSON.writeValueAsString(breakdown));
            a.setAiScoredAt(Instant.now());
            a.setAiStatus(AiStatus.DONE);      // chk_application_ai: DONE needs score + scored_at, both set above
        });
    }

    // retried on the next run; FAILED after MAX_ATTEMPTS so a broken one doesn't loop forever
    @Transactional
    public void fail(Long applicationId) {
        applicationRepository.findById(applicationId).ifPresent(a -> {
            a.setAiAttempts((short) (a.getAiAttempts() + 1));
            if (a.getAiAttempts() >= MAX_ATTEMPTS) {
                a.setAiStatus(AiStatus.FAILED);
            }
        });
    }
}
