package com.job.jobsearch.assessment.repository;

import com.job.jobsearch.assessment.entity.AttemptAnswerEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswerEntity, Long> {

    @EntityGraph(attributePaths = {"question", "selectedOptions"})
    List<AttemptAnswerEntity> findByAttemptId(Long attemptId);

    Optional<AttemptAnswerEntity> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);
}
