package com.job.jobsearch.application.controller;

import com.job.jobsearch.application.dto.ApplicationDetailResponse;
import com.job.jobsearch.application.dto.ApplicationResponse;
import com.job.jobsearch.application.dto.ApplyRequest;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.service.ApplicationDetailService;
import com.job.jobsearch.application.service.ApplicationService;
import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.common.web.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class CandidateApplicationController {
    private final ApplicationService applicationService;
    private final ApplicationDetailService applicationDetailService;

    @PostMapping("/api/jobs/{jobId}/apply")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@CurrentUserId Long userId, @PathVariable Long jobId,
                                     @Valid @RequestBody ApplyRequest request) {
        return applicationService.apply(userId, jobId, request);
    }

    @GetMapping("/api/me/applications")
    public PageResponse<ApplicationResponse> findMine(@CurrentUserId Long userId,
                                                      @RequestParam(required = false) ApplicationStatus status,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return applicationService.findMine(userId, status, page, size);
    }

    @PostMapping("/api/me/applications/{id}/withdraw")
    public ApplicationResponse withdraw(@CurrentUserId Long userId, @PathVariable Long id) {
        return applicationService.withdraw(userId, id);
    }

    // one application: timeline, test, interviews
    @GetMapping("/api/me/applications/{id}")
    public ApplicationDetailResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return applicationDetailService.forCandidate(userId, id);
    }
}
