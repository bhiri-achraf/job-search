package com.job.jobsearch.job.repository;

import com.job.jobsearch.job.entity.JobSkillEntity;
import com.job.jobsearch.job.entity.JobSkillId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface JobSkillRepository extends JpaRepository<JobSkillEntity, JobSkillId> {
    List<JobSkillEntity> findByJobIdOrderBySkillNameAsc(Long jobId);

    @Modifying
    @Query("delete from JobSkillEntity js where js.job.id = :jobId")
    void deleteAllOfJob(Long jobId);
}
