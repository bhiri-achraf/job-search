package com.job.jobsearch.job.repository;

import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.entity.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface JobRepository extends JpaRepository<JobEntity, Long> , JpaSpecificationExecutor<JobEntity> {
    Optional<JobEntity> findByIdAndCompanyId(Long id, Long companyId);
    Page<JobEntity> findByCompanyId(Long companyId, Pageable pageable);
    Page<JobEntity> findByCompanyIdAndStatus(Long companyId, JobStatus status, Pageable pageable);
    @Override
    @EntityGraph(attributePaths = {"company", "category"})
    Page<JobEntity> findAll(Specification<JobEntity> spec, Pageable pageable);
    boolean existsByIdAndCompanyId(Long id, Long companyId);

}
