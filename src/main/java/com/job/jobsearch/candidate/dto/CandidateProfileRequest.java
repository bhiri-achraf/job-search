package com.job.jobsearch.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CandidateProfileRequest(
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 200) String headline,
        @Past LocalDate birthDate,
        @Size(max = 150) String location,
        @Size(max = 30) String phone,
        String bio,
        @NotNull Boolean openToWork
        ) {
}
