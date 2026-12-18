package com.job.jobsearch.application.dto;

import com.job.jobsearch.application.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeStatusRequest(
        @NotNull ApplicationStatus status,
        @Size(max = 1000) String note
) {
}
