package com.job.jobsearch.job.entity;

import com.job.jobsearch.skill.entity.SkillEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "job_skill")
@Getter
@Setter
@NoArgsConstructor
public class JobSkillEntity {

    @EmbeddedId
    private JobSkillId id = new JobSkillId();

    @MapsId("jobId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id")
    private JobEntity job;

    @MapsId("skillId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id")
    private SkillEntity skill;

    // false = nice to have
    @Column(nullable = false)
    private boolean required = true;
}
