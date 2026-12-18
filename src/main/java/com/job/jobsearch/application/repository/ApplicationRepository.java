package com.job.jobsearch.application.repository;

import com.job.jobsearch.application.entity.ApplicationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<ApplicationEntity, Long> {
    boolean existsByCvFileId(Long fileId);
}
