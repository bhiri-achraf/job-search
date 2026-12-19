package com.job.jobsearch.job.dto;

import com.job.jobsearch.job.entity.*;

import java.time.Instant;
import java.util.List;

public record JobResponse(
        Long id,
        String title,
        String description,
        Long categoryId,
        String categoryName,
        String location,
        WorkMode workMode,
        ContractType contractType,
        ExperienceLevel experienceLevel,
        Integer salaryMin,
        Integer salaryMax,
        String currency,
        JobStatus status,
        Instant publishedAt,
        Instant closesAt,
        Long assessmentId,
        String assessmentTitle,
        Instant createdAt,
        Instant updatedAt,
        List<JobSkillResponse> skills
) {
    public static JobResponse from(JobEntity job, List<JobSkillEntity> skills) {
        JobCategoryEntity category = job.getCategory();
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                job.getLocation(),
                job.getWorkMode(),
                job.getContractType(),
                job.getExperienceLevel(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getCurrency(),
                job.getStatus(),
                job.getPublishedAt(),
                job.getClosesAt(),
                job.getAssessment() != null ? job.getAssessment().getId() : null,
                job.getAssessment() != null ? job.getAssessment().getTitle() : null,
                job.getCreatedAt(),
                job.getUpdatedAt(),
                skills.stream().map(JobSkillResponse::from).toList()
        );
    }
}
