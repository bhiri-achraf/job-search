package com.job.jobsearch.candidate.dto;

import com.job.jobsearch.candidate.entity.ExperienceEntity;

import java.time.LocalDate;

public record ExperienceResponse(
        long id,
        String jobTitle,
        String companyName,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
    public static ExperienceResponse from(ExperienceEntity entity) {
        return new ExperienceResponse(
                entity.getId(),
                entity.getJobTitle(),
                entity.getCompanyName(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getDescription()
        );
    }
}
