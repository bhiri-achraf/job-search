package com.job.jobsearch.job.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record JobSkillItem(
        @NotBlank @Size(max = 60) String name,
        boolean required
) {
}
