package com.job.jobsearch.application.entity;

import com.job.jobsearch.candidate.entity.CandidateProfileEntity;
import com.job.jobsearch.common.entity.BaseUpdatedAtEntity;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

// one candidate on one job (unique pair)
@Entity
@Table(name = "application")
@Getter
@Setter
@NoArgsConstructor
public class ApplicationEntity extends BaseUpdatedAtEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id")
    private JobEntity job;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id")
    private CandidateProfileEntity candidate;

    // the exact file sent (snapshot), not the cv_document
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cv_file_id")
    private StoredFileEntity cvFile;

    private String coverLetter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiStatus aiStatus = AiStatus.PENDING;

    // 0..100
    @Column(precision = 5, scale = 2)
    private BigDecimal aiScore;

    // jsonb: kept as a JSON string, parse it where you need it
    @JdbcTypeCode(SqlTypes.JSON)
    private String aiBreakdown;

    private Instant aiScoredAt;

    // tries of the AI worker: FAILED after 3
    @Column(nullable = false)
    private short aiAttempts;

    @Version
    @Column(nullable = false)
    private int lockVersion;
}
