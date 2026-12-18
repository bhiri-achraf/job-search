package com.job.jobsearch.application.dto;

import com.job.jobsearch.application.entity.AiStatus;
import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.candidate.entity.CandidateProfileEntity;

import java.math.BigDecimal;
import java.time.Instant;

public record EmployerApplicationResponse(
        Long id,
        ApplicationStatus status,

        // who applied
        Long candidateId,
        String candidateName,
        String candidateHeadline,       // "Java developer, 3 years"
        String candidateLocation,
        String candidateEmail,          // to contact them: they applied, so they expect it

        // what they sent
        String cvFileName,
        String cvUrl,                   // "/api/files/57": the download, with its own access check
        String coverLetter,

        // the AI ranking (employer-only)
        AiStatus aiStatus,              // PENDING / DONE / FAILED / SKIPPED
        BigDecimal aiScore,             // 0–100, null until DONE

        Instant appliedAt,
        Instant updatedAt

) {
    public static EmployerApplicationResponse from(ApplicationEntity a) {
        CandidateProfileEntity c = a.getCandidate();
        return new EmployerApplicationResponse(
                a.getId(),
                a.getStatus(),
                c.getUserId(),
                c.getFullName(),
                c.getHeadline(),
                c.getLocation(),
                c.getUser().getEmail(),
                a.getCvFile().getOriginalName(),
                "/api/files/" + a.getCvFile().getId(),
                a.getCoverLetter(),
                a.getAiStatus(),
                a.getAiScore(),
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }
}
