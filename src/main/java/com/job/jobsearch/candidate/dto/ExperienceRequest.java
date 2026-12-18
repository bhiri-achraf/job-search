package com.job.jobsearch.candidate.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ExperienceRequest(
        @NotBlank @Size(max = 150) String jobTitle,
        @NotBlank @Size(max = 150) String companyName,
        @NotNull LocalDate startDate,
        // null = current job
        LocalDate endDate,
        // text column: no database limit, this one only stops absurd payloads
        @Size(max = 5000) String description
) {
    @AssertTrue(message = "End date must be after start date")
    public boolean isDateInOrder() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
