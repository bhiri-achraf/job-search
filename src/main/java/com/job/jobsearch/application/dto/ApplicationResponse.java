package com.job.jobsearch.application.dto;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.job.entity.JobEntity;

import java.time.Instant;

public record ApplicationResponse(
        Long id,
        Long jobId,
        String jobTitle,
        String companyName,
        String companySlug,
        String companyLogoUrl,
        ApplicationStatus status,
        String cvFileName,
        String coverLetter,
        Instant createdAt,
        Instant updatedAt
) {
    public static ApplicationResponse from(ApplicationEntity application) {
        JobEntity job = application.getJob();
        CompanyEntity company = job.getCompany();
        return new ApplicationResponse(
                application.getId(),
                job.getId(),
                job.getTitle(),
                company.getName(),
                company.getSlug(),
                company.getLogoFile() != null ? "/api/companies/" + company.getSlug() + "/logo" : null,
                application.getStatus(),
                application.getCvFile().getOriginalName(),
                application.getCoverLetter(),
                application.getCreatedAt(),
                application.getUpdatedAt()
        );
    }
}
