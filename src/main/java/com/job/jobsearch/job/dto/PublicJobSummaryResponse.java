package com.job.jobsearch.job.dto;

import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.job.entity.ContractType;
import com.job.jobsearch.job.entity.ExperienceLevel;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.entity.WorkMode;

import java.time.Instant;

public record PublicJobSummaryResponse(
        Long id,
        String title,
        String companyName,
        String companySlug,
        String companyLogoUrl,
        String categoryName,
        String location,
        WorkMode workMode,
        ContractType contractType,
        ExperienceLevel experienceLevel,
        Integer salaryMin,
        Integer salaryMax,
        String currency,
        Instant publishedAt,
        Instant closesAt
) {
    public static PublicJobSummaryResponse from(JobEntity job) {
        CompanyEntity c = job.getCompany();
        return new PublicJobSummaryResponse(
                job.getId(), job.getTitle(),
                c.getName(), c.getSlug(),
                c.getLogoFile() != null ? "/api/companies/" + c.getSlug() + "/logo" : null,
                job.getCategory() != null ? job.getCategory().getName() : null,
                job.getLocation(), job.getWorkMode(), job.getContractType(), job.getExperienceLevel(),
                job.getSalaryMin(), job.getSalaryMax(), job.getCurrency(),
                job.getPublishedAt(), job.getClosesAt());
    }
}
