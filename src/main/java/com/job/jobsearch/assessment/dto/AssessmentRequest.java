package com.job.jobsearch.assessment.dto;

import com.job.jobsearch.assessment.entity.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

// The whole test in one request: create, or replace (the order of the list is the order of the questions).
// The rules between fields (exactly one correct option...) are checked in AssessmentService.
public record AssessmentRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5000) String instructions,
        @NotNull @Min(5) @Max(480) Integer durationMinutes,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal passPercent,
        @NotNull @Size(min = 1, max = 50) List<@Valid QuestionRequest> questions
) {
    public record QuestionRequest(
            @NotNull QuestionType type,
            @NotBlank @Size(max = 5000) String prompt,
            @NotNull @DecimalMin(value = "0.5") @DecimalMax("100") BigDecimal points,
            @Size(max = 30) String codeLanguage,      // CODING only
            @Size(max = 10000) String starterCode,    // CODING only
            @NotNull @Size(max = 10) List<@Valid OptionRequest> options
    ) {
    }

    public record OptionRequest(
            @NotBlank @Size(max = 500) String label,
            boolean correct
    ) {
    }
}
