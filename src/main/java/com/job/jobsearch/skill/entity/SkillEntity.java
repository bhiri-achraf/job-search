package com.job.jobsearch.skill.entity;

import com.job.jobsearch.common.entity.BaseIdEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// shared list: always save the name lower-case and trimmed (the DB checks it)
@Entity
@Table(name = "skill")
@Getter
@Setter
@NoArgsConstructor
public class SkillEntity extends BaseIdEntity {

    @Column(nullable = false, unique = true)
    private String name;
}
