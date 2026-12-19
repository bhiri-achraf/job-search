package com.job.jobsearch.assessment.dto;

import java.math.BigDecimal;
import java.time.Instant;

// one row of "my company's tests"
public record AssessmentSummaryResponse(
        Long id,
        String title,
        int durationMinutes,
        BigDecimal passPercent,
        int questionCount,
        BigDecimal maxScore,
        long attemptCount,
        Instant createdAt
) {
}
