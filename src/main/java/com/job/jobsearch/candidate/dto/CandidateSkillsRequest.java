package com.job.jobsearch.candidate.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CandidateSkillsRequest(
        @NotNull @Size(max = 50) List<@Valid CandidateSkillItem> skills
) {
}
