package com.job.jobsearch.storage.entity;

import com.job.jobsearch.common.entity.BaseEntity;
import com.job.jobsearch.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// every upload (CV, photo, logo): bytes on disk under storageKey, metadata here
@Entity
@Table(name = "stored_file")
@Getter
@Setter
@NoArgsConstructor
public class StoredFileEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private UserEntity owner;

    @Column(nullable = false, unique = true)
    private String storageKey;

    @Column(nullable = false)
    private String originalName;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private long sizeBytes;
}
