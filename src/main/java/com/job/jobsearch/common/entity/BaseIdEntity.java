package com.job.jobsearch.common.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

// for tables with only an id (education, skill, question...): no created_at column
@MappedSuperclass
@Getter
@NoArgsConstructor
public abstract class BaseIdEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
}
