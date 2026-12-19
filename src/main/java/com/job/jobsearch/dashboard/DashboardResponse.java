package com.job.jobsearch.dashboard;

import com.job.jobsearch.interview.dto.InterviewResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

// GET /api/me/dashboard: the employer's home page, every number from a GROUP BY or a COUNT
public record DashboardResponse(
        Map<String, Long> jobsByStatus,             // {"PUBLISHED": 4, "DRAFT": 1}
        Map<String, Long> applicationsByStatus,     // {"SUBMITTED": 12, "INTERVIEW": 3}
        long totalApplications,
        long applicationsThisWeek,
        BigDecimal averageAiScore,                  // null until at least one CV is scored
        long interviewsNext7Days,
        long testsToGrade,
        List<JobCount> topJobs,
        List<RecentApplication> recentApplications,
        List<InterviewResponse> upcomingInterviews
) {
    public record JobCount(Long jobId, String title, String status, long applications) {}

    public record RecentApplication(Long id, Long jobId, String candidateName, String jobTitle, String status,
                                    BigDecimal aiScore, Instant createdAt) {}
}
