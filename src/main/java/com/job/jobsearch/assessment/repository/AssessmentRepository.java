package com.job.jobsearch.assessment.repository;

import com.job.jobsearch.assessment.entity.AssessmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssessmentRepository extends JpaRepository<AssessmentEntity, Long> {

    List<AssessmentEntity> findByCompanyIdAndArchivedFalseOrderByCreatedAtDesc(Long companyId);

    // ownership: another company's assessment gives an empty result -> 404
    Optional<AssessmentEntity> findByIdAndCompanyId(Long id, Long companyId);
}
