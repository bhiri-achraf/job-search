package com.job.jobsearch.candidate.dto;

import com.job.jobsearch.candidate.entity.EducationEntity;

import java.time.LocalDate;

public record EducationResponse(
        long id,

        String degree,
        String fieldOfStudy,
        String institution,
        LocalDate startDate,
        LocalDate endDate

) {
    public static EducationResponse from(EducationEntity entity) {
        return new EducationResponse(
                entity.getId(),
                entity.getDegree(),
                entity.getFieldOfStudy(),
                entity.getInstitution(),
                entity.getStartDate(),
                entity.getEndDate()
        );
    }
}
