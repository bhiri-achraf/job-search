package com.job.jobsearch.job.repository;

import com.job.jobsearch.job.entity.JobCategoryEntity;
import org.springframework.data.repository.CrudRepository;

public interface JobCategoryRepository extends CrudRepository<JobCategoryEntity, Long> {
}
