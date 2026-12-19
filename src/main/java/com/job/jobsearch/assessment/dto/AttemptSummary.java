package com.job.jobsearch.assessment.dto;

import com.job.jobsearch.assessment.entity.AttemptStatus;

import java.math.BigDecimal;
import java.time.Instant;

// The job's test, and where this application is with it. attemptId/status are null before the candidate starts.
public record AttemptSummary(
        Long assessmentId,
        String title,
        int durationMinutes,
        int questionCount,
        Long attemptId,
        AttemptStatus status,
        Instant deadlineAt,
        Instant submittedAt,
        BigDecimal totalScore,
        BigDecimal maxScore,
        Boolean passed
) {
}
