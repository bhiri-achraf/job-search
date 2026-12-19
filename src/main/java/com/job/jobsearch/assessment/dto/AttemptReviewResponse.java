package com.job.jobsearch.assessment.dto;

import com.job.jobsearch.assessment.entity.AttemptStatus;
import com.job.jobsearch.assessment.entity.QuestionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// The RECRUITER's view of an attempt: every question, the correct options, what the candidate answered and the points
public record AttemptReviewResponse(
        Long id,
        Long applicationId,
        String title,
        AttemptStatus status,
        Instant startedAt,
        Instant deadlineAt,
        Instant submittedAt,
        BigDecimal maxScore,
        BigDecimal autoScore,
        BigDecimal manualScore,
        BigDecimal totalScore,
        BigDecimal passPercent,
        Boolean passed,
        String gradedByEmail,
        Instant gradedAt,
        List<Answer> answers
) {
    public record Answer(Long questionId, int position, QuestionType type, String prompt, BigDecimal points,
                         List<Option> options, String textAnswer, BigDecimal pointsAwarded,
                         boolean needsGrading) {
    }

    public record Option(Long id, String label, boolean correct, boolean selected) {
    }
}
