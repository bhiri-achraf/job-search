package com.job.jobsearch.candidate.controller;

import com.job.jobsearch.candidate.dto.CandidateProfileRequest;
import com.job.jobsearch.candidate.dto.CandidateProfileResponse;
import com.job.jobsearch.candidate.service.CandidateProfileService;

import com.job.jobsearch.auth.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/profile")
@RequiredArgsConstructor
public class CandidateProfileController {
    private final CandidateProfileService candidateProfileService;

    @GetMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    public CandidateProfileResponse get(@CurrentUserId Long userId) {
        return candidateProfileService.findById(userId);
    }

    @PutMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    public CandidateProfileResponse update(@CurrentUserId Long userId,
                                           @Valid @RequestBody CandidateProfileRequest request) {
        return candidateProfileService.update(userId, request);
    }

}
