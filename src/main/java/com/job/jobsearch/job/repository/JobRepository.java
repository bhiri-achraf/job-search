package com.job.jobsearch.job.repository;

import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.entity.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobRepository extends JpaRepository<JobEntity, Long> {
    Optional<JobEntity> findByIdAndCompanyId(Long id, Long companyId);
    Page<JobEntity> findByCompanyId(Long companyId, Pageable pageable);
    Page<JobEntity> findByCompanyIdAndStatus(Long companyId, JobStatus status, Pageable pageable);
}
