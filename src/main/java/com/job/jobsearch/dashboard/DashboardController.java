package com.job.jobsearch.dashboard;

import com.job.jobsearch.auth.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/api/me/dashboard")
    @PreAuthorize("hasRole('EMPLOYER')")
    public DashboardResponse get(@CurrentUserId Long userId) {
        return dashboardService.forEmployer(userId);
    }
}
