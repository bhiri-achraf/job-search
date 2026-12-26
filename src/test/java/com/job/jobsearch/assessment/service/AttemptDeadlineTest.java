package com.job.jobsearch.assessment.service;

import com.job.jobsearch.assessment.dto.AnswerRequest;
import com.job.jobsearch.assessment.entity.AssessmentAttemptEntity;
import com.job.jobsearch.assessment.entity.AssessmentEntity;
import com.job.jobsearch.assessment.entity.AssessmentQuestionEntity;
import com.job.jobsearch.assessment.entity.AttemptAnswerEntity;
import com.job.jobsearch.assessment.entity.AttemptStatus;
import com.job.jobsearch.assessment.entity.QuestionType;
import com.job.jobsearch.assessment.repository.AssessmentAttemptRepository;
import com.job.jobsearch.assessment.repository.AttemptAnswerRepository;
import com.job.jobsearch.common.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// No database here: only the rule about the deadline of an online test
@ExtendWith(MockitoExtension.class)
class AttemptDeadlineTest {

    private static final long USER = 1, ATTEMPT = 2, QUESTION = 3;

    @Mock
    AssessmentAttemptRepository attemptRepository;
    @Mock
    AttemptAnswerRepository answerRepository;
    @InjectMocks
    AttemptService attemptService;

    @Test
    void acceptsAnAnswerThatArrivesAFewSecondsLate() {
        attemptThatEnded(Duration.ofSeconds(5), AttemptStatus.IN_PROGRESS);

        attemptService.saveAnswer(USER, ATTEMPT, QUESTION, new AnswerRequest(null, "my last words"));

        ArgumentCaptor<AttemptAnswerEntity> saved = ArgumentCaptor.forClass(AttemptAnswerEntity.class);
        verify(answerRepository).save(saved.capture());
        assertEquals("my last words", saved.getValue().getTextAnswer());
    }

    @Test
    void refusesAnAnswerThatIsReallyLate() {
        attemptThatEnded(Duration.ofSeconds(11), AttemptStatus.IN_PROGRESS);
        assertRefused("Time is up");
    }

    @Test
    void refusesAnAnswerAfterTheSubmitEvenInTheExtraSeconds() {
        attemptThatEnded(Duration.ofSeconds(5), AttemptStatus.SUBMITTED);
        assertRefused("This test is already submitted");
    }

    @Test
    void theJobDoesNotCloseATestDuringTheExtraSeconds() {
        Instant before = Instant.now();
        new AttemptExpiryJob(attemptRepository, attemptService).run();

        ArgumentCaptor<Instant> limit = ArgumentCaptor.forClass(Instant.class);
        verify(attemptRepository).findIdsByStatusAndDeadlineBefore(eq(AttemptStatus.IN_PROGRESS), limit.capture());
        Duration late = Duration.between(limit.getValue(), before);
        // it closes the tests that ended about 10 seconds ago or more
        assertTrue(late.compareTo(Duration.ofSeconds(8)) > 0 && late.compareTo(Duration.ofSeconds(10)) <= 0,
                "closed after " + late);
    }

    private void assertRefused(String message) {
        ConflictException refused = assertThrows(ConflictException.class, () ->
                attemptService.saveAnswer(USER, ATTEMPT, QUESTION, new AnswerRequest(null, "too late")));
        assertEquals(message, refused.getMessage());
        verify(answerRepository, never()).save(any());
    }

    private void attemptThatEnded(Duration ago, AttemptStatus status) {
        AssessmentQuestionEntity question = new AssessmentQuestionEntity();
        ReflectionTestUtils.setField(question, "id", QUESTION);
        question.setType(QuestionType.TEXT);
        AssessmentEntity assessment = new AssessmentEntity();
        ReflectionTestUtils.setField(assessment, "questions", List.of(question));
        AssessmentAttemptEntity attempt = new AssessmentAttemptEntity();
        attempt.setAssessment(assessment);
        attempt.setStatus(status);
        attempt.setDeadlineAt(Instant.now().minus(ago));
        when(attemptRepository.findByIdAndApplicationCandidateUserId(ATTEMPT, USER)).thenReturn(Optional.of(attempt));
    }
}
