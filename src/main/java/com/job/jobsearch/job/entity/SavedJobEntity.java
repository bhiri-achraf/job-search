package com.job.jobsearch.job.entity;

import com.job.jobsearch.candidate.entity.CandidateProfileEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// a candidate's bookmark
@Entity
@Table(name = "saved_job")
@Getter
@Setter
@NoArgsConstructor
public class SavedJobEntity {

    @EmbeddedId
    private SavedJobId id = new SavedJobId();

    @MapsId("candidateId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id")
    private CandidateProfileEntity candidate;

    @MapsId("jobId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id")
    private JobEntity job;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
