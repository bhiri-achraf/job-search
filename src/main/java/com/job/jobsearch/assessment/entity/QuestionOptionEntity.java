package com.job.jobsearch.assessment.entity;

import com.job.jobsearch.common.entity.BaseIdEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "question_option")
@Getter
@Setter
@NoArgsConstructor
public class QuestionOptionEntity extends BaseIdEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private AssessmentQuestionEntity question;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String label;

    // never put this in a DTO sent to the candidate
    @Column(name = "is_correct", nullable = false)
    private boolean correct = false;
}
