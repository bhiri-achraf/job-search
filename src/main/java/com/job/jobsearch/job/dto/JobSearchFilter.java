package com.job.jobsearch.job.dto;

import com.job.jobsearch.job.entity.ContractType;
import com.job.jobsearch.job.entity.ExperienceLevel;
import com.job.jobsearch.job.entity.WorkMode;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record JobSearchFilter(
        @Size(max = 100) String q,
        Long categoryId,
        WorkMode workMode,
        ContractType contractType,
        ExperienceLevel level,
        @PositiveOrZero Integer salaryMin
) {
}
