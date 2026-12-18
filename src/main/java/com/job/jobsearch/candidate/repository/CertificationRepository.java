package com.job.jobsearch.candidate.repository;

import com.job.jobsearch.candidate.entity.CertificationEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificationRepository extends JpaRepository<CertificationEntity,Long> {
    List<CertificationEntity> findByCandidateUserIdOrderByIssueDateDesc(Long userId);
    Optional<CertificationEntity> findByIdAndCandidateUserId(Long id, Long userId);

}
