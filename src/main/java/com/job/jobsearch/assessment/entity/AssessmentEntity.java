package com.job.jobsearch.assessment.entity;

import com.job.jobsearch.common.entity.BaseUpdatedAtEntity;
import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// the test an employer builds ("assessment" because a class Test clashes with JUnit)
@Entity
@Table(name = "assessment")
@Getter
@Setter
@NoArgsConstructor
public class AssessmentEntity extends BaseUpdatedAtEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id")
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;

    @Column(nullable = false)
    private String title;

    private String instructions;

    @Column(nullable = false)
    private int durationMinutes;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal passPercent = new BigDecimal("50.00");

    @Column(nullable = false)
    private boolean archived = false;

    @Version
    @Column(nullable = false)
    private int lockVersion;

    // the questions live and die with the assessment: cascade + orphanRemoval
    @OneToMany(mappedBy = "assessment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<AssessmentQuestionEntity> questions = new ArrayList<>();
}
