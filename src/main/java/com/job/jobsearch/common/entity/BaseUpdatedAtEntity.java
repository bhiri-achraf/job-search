package com.job.jobsearch.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// id + created_at + updated_at
@MappedSuperclass
@Getter
@NoArgsConstructor
public abstract class BaseUpdatedAtEntity extends BaseEntity {

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
