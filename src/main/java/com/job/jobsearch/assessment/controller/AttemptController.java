package com.job.jobsearch.assessment.controller;

import com.job.jobsearch.assessment.dto.*;
import com.job.jobsearch.assessment.service.AttemptService;
import com.job.jobsearch.auth.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// two audiences: the candidate taking the test (/api/me/...) and the recruiter grading it (/api/attempts/...)
@RestController
@RequiredArgsConstructor
public class AttemptController {

    private final AttemptService attemptService;

    @PostMapping("/api/me/applications/{applicationId}/attempt")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CANDIDATE')")
    public CandidateAttemptResponse start(@CurrentUserId Long userId, @PathVariable Long applicationId) {
        return attemptService.start(userId, applicationId);
    }

    @GetMapping("/api/me/attempts/{id}")
    @PreAuthorize("hasRole('CANDIDATE')")
    public CandidateAttemptResponse getMine(@CurrentUserId Long userId, @PathVariable Long id) {
        return attemptService.getMine(userId, id);
    }

    @PutMapping("/api/me/attempts/{id}/answers/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('CANDIDATE')")
    public void saveAnswer(@CurrentUserId Long userId, @PathVariable Long id, @PathVariable Long questionId,
                           @Valid @RequestBody AnswerRequest request) {
        attemptService.saveAnswer(userId, id, questionId, request);
    }

    @PostMapping("/api/me/attempts/{id}/submit")
    @PreAuthorize("hasRole('CANDIDATE')")
    public CandidateAttemptResponse submit(@CurrentUserId Long userId, @PathVariable Long id) {
        return attemptService.submit(userId, id);
    }

    @GetMapping("/api/attempts/{id}")
    @PreAuthorize("hasRole('EMPLOYER')")
    public AttemptReviewResponse review(@CurrentUserId Long userId, @PathVariable Long id) {
        return attemptService.review(userId, id);
    }

    @PutMapping("/api/attempts/{id}/answers/{questionId}/grade")
    @PreAuthorize("hasRole('EMPLOYER')")
    public AttemptReviewResponse grade(@CurrentUserId Long userId, @PathVariable Long id, @PathVariable Long questionId,
                                       @Valid @RequestBody GradeRequest request) {
        return attemptService.grade(userId, id, questionId, request);
    }
}
