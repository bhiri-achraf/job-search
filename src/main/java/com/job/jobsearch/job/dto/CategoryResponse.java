package com.job.jobsearch.job.dto;

import com.job.jobsearch.job.entity.JobCategoryEntity;

public record CategoryResponse(Long id, String name, String slug) {
    public static CategoryResponse from(JobCategoryEntity c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getSlug());
    }
}
