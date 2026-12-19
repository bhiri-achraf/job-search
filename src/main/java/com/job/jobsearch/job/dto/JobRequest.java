package com.job.jobsearch.job.dto;

import com.job.jobsearch.job.entity.ContractType;
import com.job.jobsearch.job.entity.ExperienceLevel;
import com.job.jobsearch.job.entity.WorkMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public record JobRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 20000) String description,      // text column: our own limit
        Long categoryId,                                      // optional; checked in the service (404 if unknown)
        @Size(max = 150) String location,
        @NotNull WorkMode workMode,                           // ONSITE / HYBRID / REMOTE
        @NotNull ContractType contractType,                   // FULL_TIME / PART_TIME / CONTRACT / INTERNSHIP
        ExperienceLevel experienceLevel,                      // optional: JUNIOR / MID / SENIOR / LEAD
        @PositiveOrZero Integer salaryMin,
        @PositiveOrZero Integer salaryMax,
        @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter code like TND or EUR") String currency,
        @Future Instant closesAt,
        Long assessmentId,                                    // optional test (one of my company's), checked in the service                             // optional deadline to apply
        @NotNull @Size(max = 30) List<@Valid JobSkillItem> skills
) {
    @AssertTrue(message = "salaryMax must be greater than or equal to salaryMin")
    public boolean isSalaryRangeValid() {
        return salaryMin == null || salaryMax == null || salaryMax >= salaryMin;
    }
}
