package com.job.jobsearch.interview.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.interview.dto.CompleteInterviewRequest;
import com.job.jobsearch.interview.dto.InterviewRequest;
import com.job.jobsearch.interview.dto.InterviewResponse;
import com.job.jobsearch.interview.service.InterviewService;
import com.job.jobsearch.user.entity.UserRole;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping("/api/applications/{applicationId}/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYER')")
    public InterviewResponse schedule(@CurrentUserId Long userId, @PathVariable Long applicationId,
                                      @Valid @RequestBody InterviewRequest request) {
        return interviewService.schedule(userId, applicationId, request);
    }

    // candidates and recruiters: the role in the token decides which list
    @GetMapping("/api/me/interviews")
    @PreAuthorize("hasAnyRole('CANDIDATE', 'EMPLOYER')")
    public List<InterviewResponse> findMine(@CurrentUserId Long userId, @AuthenticationPrincipal Jwt jwt) {
        return interviewService.findMine(userId, UserRole.valueOf(jwt.getClaimAsString("role")));
    }

    @PostMapping("/api/interviews/{id}/cancel")
    @PreAuthorize("hasRole('EMPLOYER')")
    public InterviewResponse cancel(@CurrentUserId Long userId, @PathVariable Long id) {
        return interviewService.cancel(userId, id);
    }

    @PostMapping("/api/interviews/{id}/complete")
    @PreAuthorize("hasRole('EMPLOYER')")
    public InterviewResponse complete(@CurrentUserId Long userId, @PathVariable Long id,
                                      @Valid @RequestBody CompleteInterviewRequest request) {
        return interviewService.complete(userId, id, request);
    }

    @PostMapping("/api/interviews/{id}/no-show")
    @PreAuthorize("hasRole('EMPLOYER')")
    public InterviewResponse noShow(@CurrentUserId Long userId, @PathVariable Long id) {
        return interviewService.noShow(userId, id);
    }
}
