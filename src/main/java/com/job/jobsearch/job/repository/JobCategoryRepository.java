package com.job.jobsearch.job.repository;

import com.job.jobsearch.job.entity.JobCategoryEntity;
import org.springframework.data.repository.CrudRepository;

public interface JobCategoryRepository extends CrudRepository<JobCategoryEntity, Long> {

    java.util.List<JobCategoryEntity> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsBySlug(String slug);
}
