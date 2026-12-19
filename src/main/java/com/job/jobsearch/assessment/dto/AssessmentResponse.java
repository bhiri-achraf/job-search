package com.job.jobsearch.assessment.dto;

import com.job.jobsearch.assessment.entity.AssessmentEntity;
import com.job.jobsearch.assessment.entity.AssessmentQuestionEntity;
import com.job.jobsearch.assessment.entity.QuestionOptionEntity;
import com.job.jobsearch.assessment.entity.QuestionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// The EMPLOYER's view: it contains `correct`. Never send it to a candidate (see CandidateAttemptResponse).
public record AssessmentResponse(
        Long id,
        String title,
        String instructions,
        int durationMinutes,
        BigDecimal passPercent,
        boolean archived,
        BigDecimal maxScore,
        long attemptCount,          // > 0: the questions can't change any more (duplicate it)
        Instant createdAt,
        List<QuestionResponse> questions
) {
    public record QuestionResponse(Long id, int position, QuestionType type, String prompt, BigDecimal points,
                                   String codeLanguage, String starterCode, List<OptionResponse> options) {
        static QuestionResponse from(AssessmentQuestionEntity q) {
            return new QuestionResponse(q.getId(), q.getPosition(), q.getType(), q.getPrompt(), q.getPoints(),
                    q.getCodeLanguage(), q.getStarterCode(), q.getOptions().stream().map(OptionResponse::from).toList());
        }
    }

    public record OptionResponse(Long id, int position, String label, boolean correct) {
        static OptionResponse from(QuestionOptionEntity o) {
            return new OptionResponse(o.getId(), o.getPosition(), o.getLabel(), o.isCorrect());
        }
    }

    public static AssessmentResponse from(AssessmentEntity a, long attemptCount) {
        return new AssessmentResponse(a.getId(), a.getTitle(), a.getInstructions(), a.getDurationMinutes(),
                a.getPassPercent(), a.isArchived(), maxScore(a), attemptCount, a.getCreatedAt(),
                a.getQuestions().stream().map(QuestionResponse::from).toList());
    }

    public static BigDecimal maxScore(AssessmentEntity a) {
        return a.getQuestions().stream().map(AssessmentQuestionEntity::getPoints).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
