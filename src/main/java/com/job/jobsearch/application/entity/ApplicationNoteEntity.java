package com.job.jobsearch.application.entity;

import com.job.jobsearch.common.entity.BaseEntity;
import com.job.jobsearch.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// private to the recruiters
@Entity
@Table(name = "application_note")
@Getter
@Setter
@NoArgsConstructor
public class ApplicationNoteEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private ApplicationEntity application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private UserEntity author;

    @Column(nullable = false)
    private String body;
}
