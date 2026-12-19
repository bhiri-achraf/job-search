package com.job.jobsearch.assessment.dto;

import com.job.jobsearch.assessment.entity.AttemptStatus;
import com.job.jobsearch.assessment.entity.QuestionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// The CANDIDATE's view of an attempt: the questions WITHOUT the correct options, and their own saved answers.
// No record here has a `correct` field: it can't leak by mistake (GUIDE stage 7).
public record CandidateAttemptResponse(
        Long id,
        Long applicationId,
        String title,
        String instructions,
        AttemptStatus status,
        Instant startedAt,
        Instant deadlineAt,
        Instant submittedAt,
        Instant serverNow,          // so the front's timer doesn't depend on the computer's clock
        BigDecimal maxScore,
        BigDecimal totalScore,      // only once GRADED
        Boolean passed,
        List<Question> questions
) {
    public record Question(Long id, int position, QuestionType type, String prompt, BigDecimal points,
                           String codeLanguage, String starterCode, List<Option> options,
                           List<Long> selectedOptionIds, String textAnswer) {
    }

    public record Option(Long id, String label) {
    }
}
