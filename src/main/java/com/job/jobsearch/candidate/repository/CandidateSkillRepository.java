package com.job.jobsearch.candidate.repository;

import com.job.jobsearch.candidate.entity.CandidateSkillEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import com.job.jobsearch.candidate.entity.CandidateSkillId;
import java.util.List;

public interface CandidateSkillRepository extends JpaRepository<CandidateSkillEntity,CandidateSkillId> {
    // GET /api/me/skills
    List<CandidateSkillEntity> findByCandidateUserIdOrderBySkillNameAsc(Long userId);

    // PUT: wipe my old list in ONE SQL statement
    @Modifying
    @Query("delete from CandidateSkillEntity cs where cs.candidate.userId = :userId")
    void deleteAllOfCandidate(Long userId);
}
