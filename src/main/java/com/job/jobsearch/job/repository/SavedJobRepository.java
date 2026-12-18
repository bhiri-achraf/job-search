package com.job.jobsearch.job.repository;

import com.job.jobsearch.job.entity.SavedJobEntity;
import com.job.jobsearch.job.entity.SavedJobId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedJobRepository extends JpaRepository<SavedJobEntity, SavedJobId> {
    @EntityGraph(attributePaths = {"job", "job.company", "job.category"})
    Page<SavedJobEntity> findByCandidateUserId(Long userId, Pageable pageable);
}
