package com.job.jobsearch.job.entity;

import com.job.jobsearch.common.entity.BaseIdEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "job_category")
@Getter
@Setter
@NoArgsConstructor
public class JobCategoryEntity extends BaseIdEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;
}
