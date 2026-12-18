package com.job.jobsearch.candidate.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EducationRequest(
        @NotBlank @Size(max = 150) String degree,
        @Size(max = 150) String fieldOfStudy,
        @NotBlank @Size(max = 150) String institution,
        LocalDate startDate,
        LocalDate endDate
        ) {
        @AssertTrue(message = "End date must be after start date")
        public boolean isDateInOrder(){
                return startDate == null || endDate == null || !endDate.isBefore(startDate);
        }

}
