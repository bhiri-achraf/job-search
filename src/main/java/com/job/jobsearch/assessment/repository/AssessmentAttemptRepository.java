package com.job.jobsearch.assessment.repository;

import com.job.jobsearch.assessment.entity.AssessmentAttemptEntity;
import com.job.jobsearch.assessment.entity.AttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AssessmentAttemptRepository extends JpaRepository<AssessmentAttemptEntity, Long> {

    Optional<AssessmentAttemptEntity> findByApplicationId(Long applicationId);

    // the candidate's own attempt: through application -> candidate
    Optional<AssessmentAttemptEntity> findByIdAndApplicationCandidateUserId(Long id, Long userId);

    // a recruiter's: the application's job must belong to their company
    Optional<AssessmentAttemptEntity> findByIdAndApplicationJobCompanyId(Long id, Long companyId);

    boolean existsByAssessmentId(Long assessmentId);

    // attempts per test of one company, in ONE query: [assessmentId, count]
    @Query("select a.assessment.id, count(a) from AssessmentAttemptEntity a where a.assessment.company.id = :companyId group by a.assessment.id")
    List<Object[]> countPerAssessment(Long companyId);

    long countByAssessmentId(Long assessmentId);

    // the expiry job: uses the partial index idx_attempt_open
    @Query("select a.id from AssessmentAttemptEntity a where a.status = :status and a.deadlineAt < :now")
    List<Long> findIdsByStatusAndDeadlineBefore(AttemptStatus status, Instant now);
}
