package com.job.jobsearch.job.controller;

import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.job.dto.JobSearchFilter;
import com.job.jobsearch.job.dto.PublicJobResponse;
import com.job.jobsearch.job.dto.PublicJobSummaryResponse;
import com.job.jobsearch.job.service.JobSearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class PublicJobController {
    private final JobSearchService jobSearchService;

    @GetMapping
    public PageResponse<PublicJobSummaryResponse> search(@Valid @ModelAttribute JobSearchFilter filter,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "20") int size,
                                                         @RequestParam(required = false) String sort) {
        return jobSearchService.search(filter, page, size, sort);
    }

    @GetMapping("/{id}")
    public PublicJobResponse getPublic(@PathVariable Long id) {
        return jobSearchService.getPublic(id);
    }
}
