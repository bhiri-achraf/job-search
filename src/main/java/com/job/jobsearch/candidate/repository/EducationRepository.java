package com.job.jobsearch.candidate.repository;

import com.job.jobsearch.candidate.entity.EducationEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EducationRepository extends JpaRepository<EducationEntity, Long> {
    List<EducationEntity> findByCandidateUserIdOrderByStartDateDesc(Long userId);
    Optional<EducationEntity> findByIdAndCandidateUserId(Long id, Long userId);

}
