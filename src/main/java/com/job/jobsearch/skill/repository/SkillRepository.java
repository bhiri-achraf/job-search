package com.job.jobsearch.skill.repository;

import com.job.jobsearch.skill.entity.SkillEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SkillRepository extends JpaRepository<SkillEntity,Long> {
    Optional<SkillEntity> findByName(String name);
}
