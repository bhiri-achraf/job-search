package com.job.jobsearch.candidate.dto;

import com.job.jobsearch.candidate.entity.CandidateProfileEntity;



import java.time.LocalDate;

public record CandidateProfileResponse(
        String fullName,
        String headline,
        LocalDate birthDate,
        String location,
        String phone,
        String bio,
        boolean openToWork

        ) {
    public static CandidateProfileResponse from(CandidateProfileEntity candidateProfileEntity) {
        return new CandidateProfileResponse(
                candidateProfileEntity.getFullName(),
                candidateProfileEntity.getHeadline(),
                candidateProfileEntity.getBirthdate(),
                candidateProfileEntity.getLocation(),
                candidateProfileEntity.getPhone(),
                candidateProfileEntity.getBio(),
                candidateProfileEntity.isOpenToWork()
        );
    }
}
