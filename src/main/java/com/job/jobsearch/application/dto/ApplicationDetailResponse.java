package com.job.jobsearch.application.dto;

import com.job.jobsearch.assessment.dto.AttemptSummary;
import com.job.jobsearch.interview.dto.InterviewResponse;

import java.util.List;

// GET /api/me/applications/{id}: the candidate's own application, its timeline, the test and the interviews
public record ApplicationDetailResponse(
        ApplicationResponse application,
        List<TimelineItem> timeline,
        AttemptSummary assessment,          // null when the job has no test
        List<InterviewResponse> interviews
) {
}
