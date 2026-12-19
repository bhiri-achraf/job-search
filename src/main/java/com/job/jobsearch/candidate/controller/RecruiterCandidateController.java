package com.job.jobsearch.candidate.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.candidate.dto.CandidateView;
import com.job.jobsearch.candidate.service.CandidateViewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RecruiterCandidateController {

    private final CandidateViewService candidateViewService;

    @GetMapping("/api/candidates/{id}")
    @PreAuthorize("hasRole('EMPLOYER')")
    public CandidateView get(@CurrentUserId Long userId, @PathVariable Long id) {
        return candidateViewService.forRecruiter(userId, id);
    }
}
