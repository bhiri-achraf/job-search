package com.job.jobsearch.candidate.entity;

import com.job.jobsearch.common.entity.BaseIdEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "certification")
@Getter
@Setter
@NoArgsConstructor
public class CertificationEntity extends BaseIdEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id")
    private CandidateProfileEntity candidate;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String issuer;

    private LocalDate issueDate;

    private LocalDate expirationDate;

    private String credentialUrl;
}
