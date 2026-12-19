package com.job.jobsearch.application.repository;

import com.job.jobsearch.application.entity.ApplicationStatusHistoryEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface ApplicationStatusHistoryRepository extends CrudRepository<ApplicationStatusHistoryEntity, Long> {

    // the timeline, oldest first
    List<ApplicationStatusHistoryEntity> findByApplicationIdOrderByIdAsc(Long applicationId);
}
