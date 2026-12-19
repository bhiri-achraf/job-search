package com.job.jobsearch.assessment.controller;

import com.job.jobsearch.assessment.dto.AssessmentRequest;
import com.job.jobsearch.assessment.dto.AssessmentResponse;
import com.job.jobsearch.assessment.dto.AssessmentSummaryResponse;
import com.job.jobsearch.assessment.service.AssessmentService;
import com.job.jobsearch.auth.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assessments")
@PreAuthorize("hasRole('EMPLOYER')")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentService assessmentService;

    @GetMapping
    public List<AssessmentSummaryResponse> findMine(@CurrentUserId Long userId) {
        return assessmentService.findMine(userId);
    }

    @GetMapping("/{id}")
    public AssessmentResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return assessmentService.get(userId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssessmentResponse create(@CurrentUserId Long userId, @Valid @RequestBody AssessmentRequest request) {
        return assessmentService.create(userId, request);
    }

    // the whole test is replaced: the order of `questions` is the new order (GUIDE "order" endpoint folded in)
    @PutMapping("/{id}")
    public AssessmentResponse update(@CurrentUserId Long userId, @PathVariable Long id,
                                     @Valid @RequestBody AssessmentRequest request) {
        return assessmentService.update(userId, id, request);
    }

    @PostMapping("/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public AssessmentResponse duplicate(@CurrentUserId Long userId, @PathVariable Long id) {
        return assessmentService.duplicate(userId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@CurrentUserId Long userId, @PathVariable Long id) {
        assessmentService.archive(userId, id);
    }
}
