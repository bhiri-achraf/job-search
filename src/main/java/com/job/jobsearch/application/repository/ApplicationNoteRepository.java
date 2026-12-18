package com.job.jobsearch.application.repository;


import com.job.jobsearch.application.entity.ApplicationNoteEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationNoteRepository extends JpaRepository<ApplicationNoteEntity, Long> {
    // oldest first, like a conversation; uses your index (application_id, id)
    @EntityGraph(attributePaths = {"author"})
    List<ApplicationNoteEntity> findByApplicationIdOrderByIdAsc(Long applicationId);
}
