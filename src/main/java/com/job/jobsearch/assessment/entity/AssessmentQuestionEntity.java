package com.job.jobsearch.assessment.entity;

import com.job.jobsearch.common.entity.BaseIdEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "assessment_question")
@Getter
@Setter
@NoArgsConstructor
public class AssessmentQuestionEntity extends BaseIdEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id")
    private AssessmentEntity assessment;

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionType type;

    @Column(nullable = false)
    private String prompt;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal points = BigDecimal.ONE;

    // CODING only
    private String codeLanguage;

    // CODING only
    private String starterCode;

    // SINGLE_CHOICE / MULTIPLE_CHOICE only
    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<QuestionOptionEntity> options = new ArrayList<>();
}
