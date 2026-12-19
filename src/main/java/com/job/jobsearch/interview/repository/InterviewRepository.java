package com.job.jobsearch.interview.repository;

import com.job.jobsearch.interview.entity.InterviewEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface InterviewRepository extends JpaRepository<InterviewEntity, Long> {


    // candidate's agenda
    @EntityGraph(attributePaths = {"application", "application.job", "application.job.company",
            "application.candidate", "interviewer"})
    List<InterviewEntity> findByApplicationCandidateUserIdOrderByScheduledAtAsc(Long userId);

    // recruiter's agenda: every interview of the company
    @EntityGraph(attributePaths = {"application", "application.job", "application.job.company",
            "application.candidate", "interviewer"})
    List<InterviewEntity> findByApplicationJobCompanyIdOrderByScheduledAtAsc(Long companyId);

    @EntityGraph(attributePaths = {"interviewer"})
    List<InterviewEntity> findByApplicationIdOrderByScheduledAtAsc(Long applicationId);

    Optional<InterviewEntity> findByIdAndApplicationJobCompanyId(Long id, Long companyId);

    // does this interviewer already have a SCHEDULED interview overlapping [start, end)?
    // Native SQL: JPQL can't add "duration_minutes minutes" to a timestamp
    @Query(value = """
            select exists(
              select 1 from interview
              where interviewer_id = :interviewerId
                and status = 'SCHEDULED'
                and scheduled_at < :end
                and scheduled_at + make_interval(mins => duration_minutes) > :start)
            """, nativeQuery = true)
    boolean interviewerBusy(Long interviewerId, Instant start, Instant end);

    // dashboard: SCHEDULED interviews of the company in [from, to)
    @Query("""
            select count(i) from InterviewEntity i
            where i.application.job.company.id = :companyId and i.status = 'SCHEDULED'
              and i.scheduledAt >= :from and i.scheduledAt < :to
            """)
    long countScheduledBetween(Long companyId, Instant from, Instant to);
}
