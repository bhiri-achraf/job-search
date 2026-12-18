package com.job.jobsearch.application.dto;

import jakarta.validation.constraints.Size;

public record ApplyRequest(
        Long cvId,
        @Size(max = 5000) String coverLetter
) {
}
