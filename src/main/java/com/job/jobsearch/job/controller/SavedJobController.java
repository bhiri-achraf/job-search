package com.job.jobsearch.job.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.job.dto.PublicJobSummaryResponse;
import com.job.jobsearch.job.service.SavedJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/saved-jobs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class SavedJobController {
    private final SavedJobService savedJobService;

    @GetMapping
    public PageResponse<PublicJobSummaryResponse> findMine(@CurrentUserId Long userId,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return savedJobService.findMine(userId, page, size);
    }

    @PutMapping("/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@CurrentUserId Long userId, @PathVariable Long jobId) {
        savedJobService.save(userId, jobId);
    }

    @DeleteMapping("/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsave(@CurrentUserId Long userId, @PathVariable Long jobId) {
        savedJobService.unsave(userId, jobId);
    }
}
