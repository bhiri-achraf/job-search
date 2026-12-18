package com.job.jobsearch.application.repository;

import com.job.jobsearch.application.entity.ApplicationStatusHistoryEntity;
import org.springframework.data.repository.CrudRepository;

public interface ApplicationStatusHistoryRepository extends CrudRepository<ApplicationStatusHistoryEntity, Long> {
}
