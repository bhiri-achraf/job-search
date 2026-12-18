package com.job.jobsearch.application.repository;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.entity.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<ApplicationEntity, Long> {
    boolean existsByCvFileId(Long fileId);
    boolean existsByJobIdAndCandidateUserId(Long jobId, Long userId);
    @EntityGraph(attributePaths = {"job", "job.company", "cvFile"})
    Page<ApplicationEntity> findByCandidateUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.company", "cvFile"})
    Page<ApplicationEntity> findByCandidateUserIdAndStatus(Long userId, ApplicationStatus status, Pageable pageable);

    Optional<ApplicationEntity> findByIdAndCandidateUserId(Long id, Long userId);
    @EntityGraph(attributePaths = {"candidate", "candidate.user", "cvFile"})
    Page<ApplicationEntity> findByJobId(Long jobId, Pageable pageable);

    @EntityGraph(attributePaths = {"candidate", "candidate.user", "cvFile"})
    Page<ApplicationEntity> findByJobIdAndStatus(Long jobId, ApplicationStatus status, Pageable pageable);
    // the application, but only if its job belongs to this company
    @EntityGraph(attributePaths = {"candidate", "candidate.user", "cvFile"})
    Optional<ApplicationEntity> findByIdAndJobCompanyId(Long id, Long companyId);
    // was this file sent in an application to one of this company's jobs?
    boolean existsByCvFileIdAndJobCompanyId(Long fileId, Long companyId);
    boolean existsByIdAndJobCompanyId(Long id, Long companyId);
}
