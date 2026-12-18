package com.job.jobsearch.job.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.job.dto.JobRequest;
import com.job.jobsearch.job.dto.JobResponse;
import com.job.jobsearch.job.dto.JobSummaryResponse;
import com.job.jobsearch.job.entity.JobStatus;
import com.job.jobsearch.job.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/jobs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('EMPLOYER')")
public class MyJobController {
    private final JobService jobService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(@CurrentUserId Long id, @Valid @RequestBody JobRequest jobRequest) {
        return jobService.create(id, jobRequest);
    }

    @GetMapping("/{id}")
    public JobResponse getMine(@CurrentUserId Long userId, @PathVariable Long id) {
        return jobService.getMine(userId, id);
    }

    @PutMapping("/{id}")
    public JobResponse update(@CurrentUserId Long userId, @PathVariable Long id,
                              @Valid @RequestBody JobRequest request) {
        return jobService.update(userId, id, request);
    }

    @GetMapping
    public PageResponse<JobSummaryResponse> findMine(@CurrentUserId Long userId,
                                                     @RequestParam(required = false) JobStatus status,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size,
                                                     @RequestParam(required = false) String sort) {
        return jobService.findMine(userId, status, page, size, sort);
    }

    @PostMapping("/{id}/publish")
    public JobResponse publish(@CurrentUserId Long userId, @PathVariable Long id) {
        return jobService.publish(userId, id);
    }

    @PostMapping("/{id}/close")
    public JobResponse close(@CurrentUserId Long userId, @PathVariable Long id) {
        return jobService.close(userId, id);
    }
}
