package com.job.jobsearch.assessment.entity;

import com.job.jobsearch.common.entity.BaseIdEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "attempt_answer")
@Getter
@Setter
@NoArgsConstructor
public class AttemptAnswerEntity extends BaseIdEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id")
    private AssessmentAttemptEntity attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private AssessmentQuestionEntity question;

    // TEXT and CODING
    private String textAnswer;

    // auto for choice questions, given by a recruiter for TEXT / CODING
    @Column(precision = 6, scale = 2)
    private BigDecimal pointsAwarded;

    // last time the candidate changed this answer
    @UpdateTimestamp
    @Column(nullable = false)
    private Instant answeredAt;

    // ticked options: attempt_answer_option is a pure join table (no extra column), so @ManyToMany is fine
    @ManyToMany
    @JoinTable(name = "attempt_answer_option",
            joinColumns = @JoinColumn(name = "answer_id"),
            inverseJoinColumns = @JoinColumn(name = "option_id"))
    private Set<QuestionOptionEntity> selectedOptions = new HashSet<>();
}
