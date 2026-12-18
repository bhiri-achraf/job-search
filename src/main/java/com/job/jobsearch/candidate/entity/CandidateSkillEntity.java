package com.job.jobsearch.candidate.entity;

import com.job.jobsearch.skill.entity.SkillEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// join table with an extra column (level), so it's an entity and not a @ManyToMany
@Entity
@Table(name = "candidate_skill")
@Getter
@Setter
@NoArgsConstructor
public class CandidateSkillEntity {

    @EmbeddedId
    private CandidateSkillId id = new CandidateSkillId();

    @MapsId("candidateId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id")
    private CandidateProfileEntity candidate;

    @MapsId("skillId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id")
    private SkillEntity skill;

    // 1..5
    @Column(nullable = false)
    private short level = 3;
}
