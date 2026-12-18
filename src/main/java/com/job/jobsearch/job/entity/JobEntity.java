package com.job.jobsearch.job.entity;

import com.job.jobsearch.assessment.entity.AssessmentEntity;
import com.job.jobsearch.common.entity.BaseUpdatedAtEntity;
import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "job")
@Getter
@Setter
@NoArgsConstructor
public class JobEntity extends BaseUpdatedAtEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id")
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private JobCategoryEntity category;

    // optional test for this job
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id")
    private AssessmentEntity assessment;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkMode workMode = WorkMode.ONSITE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContractType contractType;

    @Enumerated(EnumType.STRING)
    private ExperienceLevel experienceLevel;

    private Integer salaryMin;

    private Integer salaryMax;

    // char(3) in the database, not varchar: tell Hibernate the JDBC type so validation passes
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3)
    private String currency = "TND";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status = JobStatus.DRAFT;

    // required as soon as the job leaves DRAFT
    private Instant publishedAt;

    // apply deadline, optional
    private Instant closesAt;

    @Version
    @Column(nullable = false)
    private int lockVersion;
}
