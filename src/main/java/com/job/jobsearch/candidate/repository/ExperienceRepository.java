package com.job.jobsearch.candidate.repository;

import com.job.jobsearch.candidate.entity.ExperienceEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExperienceRepository extends JpaRepository<ExperienceEntity, Long> {
    // GET /api/me/experiences: all of mine, most recent job first
    List<ExperienceEntity> findByCandidateUserIdOrderByStartDateDesc(Long userId);

    // PUT / DELETE /api/me/experiences/{id}: only if it's mine, else empty → 404
    Optional<ExperienceEntity> findByIdAndCandidateUserId(Long id, Long userId);

}
