package com.job.jobsearch.job.dto;

import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.job.entity.*;

import java.time.Instant;
import java.util.List;

public record PublicJobResponse(
        Long id,
        String title,
        String description,
        String companyName,
        String companySlug,
        String companyLogoUrl,
        String companyAbout,
        String categoryName,
        String location,
        WorkMode workMode,
        ContractType contractType,
        ExperienceLevel experienceLevel,
        Integer salaryMin,
        Integer salaryMax,
        String currency,
        Instant publishedAt,
        Instant closesAt,
        List<JobSkillResponse> skills
) {
    public static PublicJobResponse from(JobEntity job, List<JobSkillEntity> skills) {
        CompanyEntity c = job.getCompany();
        return new PublicJobResponse(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                c.getName(),
                c.getSlug(),
                c.getLogoFile() != null ? "/api/companies/" + c.getSlug() + "/logo" : null,
                c.getAbout(),
                job.getCategory() != null ? job.getCategory().getName() : null,
                job.getLocation(),
                job.getWorkMode(),
                job.getContractType(),
                job.getExperienceLevel(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getCurrency(),
                job.getPublishedAt(),
                job.getClosesAt(),
                skills.stream().map(JobSkillResponse::from).toList()
        );
    }
}
