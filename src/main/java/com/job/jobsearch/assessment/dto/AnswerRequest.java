package com.job.jobsearch.assessment.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

// PUT /api/me/attempts/{id}/answers/{questionId}: choice questions send optionIds, TEXT/CODING send textAnswer
public record AnswerRequest(
        @Size(max = 10) List<Long> optionIds,
        @Size(max = 20000) String textAnswer
) {
}
