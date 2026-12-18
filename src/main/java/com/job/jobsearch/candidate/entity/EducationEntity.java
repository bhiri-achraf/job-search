package com.job.jobsearch.candidate.entity;

import com.job.jobsearch.common.entity.BaseIdEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "education")
@Getter
@Setter
@NoArgsConstructor
public class EducationEntity extends BaseIdEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id")
    private CandidateProfileEntity candidate;

    @Column(nullable = false)
    private String degree;

    private String fieldOfStudy;

    @Column(nullable = false)
    private String institution;

    private LocalDate startDate;

    // null = still studying
    private LocalDate endDate;
}
