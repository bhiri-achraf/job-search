package com.job.jobsearch.interview.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record CompleteInterviewRequest(
        @Size(max = 5000) String feedback,
        @Min(1) @Max(5) Short rating
) {
}
