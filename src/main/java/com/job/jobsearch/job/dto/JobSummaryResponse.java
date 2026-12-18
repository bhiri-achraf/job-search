package com.job.jobsearch.job.dto;

import com.job.jobsearch.job.entity.ContractType;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.entity.JobStatus;
import com.job.jobsearch.job.entity.WorkMode;

import java.time.Instant;

public record JobSummaryResponse(
        Long id,
        String title,
        JobStatus status,
        WorkMode workMode,
        ContractType contractType,
        String location,
        Instant publishedAt,
        Instant closesAt,
        Instant createdAt
) {
    public static JobSummaryResponse from(JobEntity job){
        return new JobSummaryResponse(
                job.getId(),
                job.getTitle(),
                job.getStatus(),
                job.getWorkMode(),
                job.getContractType(),
                job.getLocation(),
                job.getPublishedAt(),
                job.getClosesAt(),
                job.getCreatedAt()
        );
    }
}
