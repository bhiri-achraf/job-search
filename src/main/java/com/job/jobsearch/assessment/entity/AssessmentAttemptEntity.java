package com.job.jobsearch.assessment.entity;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.common.entity.BaseIdEntity;
import com.job.jobsearch.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

// one candidate taking the job's assessment, once per application
@Entity
@Table(name = "assessment_attempt")
@Getter
@Setter
@NoArgsConstructor
public class AssessmentAttemptEntity extends BaseIdEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", unique = true)
    private ApplicationEntity application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id")
    private AssessmentEntity assessment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    @Column(nullable = false, updatable = false)
    private Instant startedAt;

    // startedAt + duration: the timer lives on the server
    @Column(nullable = false, updatable = false)
    private Instant deadlineAt;

    private Instant submittedAt;

    // sum of the question points, copied when the attempt starts
    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal maxScore;

    @Column(precision = 7, scale = 2)
    private BigDecimal autoScore;

    @Column(precision = 7, scale = 2)
    private BigDecimal manualScore;

    @Column(precision = 7, scale = 2)
    private BigDecimal totalScore;

    private Boolean passed;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "graded_by")
    private UserEntity gradedBy;

    private Instant gradedAt;

    @Version
    @Column(nullable = false)
    private int lockVersion;
}
