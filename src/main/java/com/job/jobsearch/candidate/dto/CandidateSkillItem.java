package com.job.jobsearch.candidate.dto;

import jakarta.validation.constraints.*;

public record CandidateSkillItem(
        @NotBlank @Size(max = 60) String name,       // skill.name is varchar(60)
        @NotNull @Min(1) @Max(5) Short level         // 1 = beginner ... 5 = expert
) {}