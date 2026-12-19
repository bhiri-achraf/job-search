package com.job.jobsearch.application.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.assessment.dto.AttemptSummary;
import com.job.jobsearch.candidate.dto.CandidateView;
import com.job.jobsearch.interview.dto.InterviewResponse;

import java.util.List;

// GET /api/applications/{id}: everything a recruiter needs on one page
public record EmployerApplicationDetailResponse(
        EmployerApplicationResponse application,
        Long jobId,
        String jobTitle,
        boolean jobHasAssessment,
        List<ApplicationStatus> nextStatuses,   // the moves the state machine allows from here
        @JsonRawValue String aiBreakdown,       // the jsonb as it is: {"score":..,"skills":..,"strengths":[..]}
        CandidateView candidate,
        List<TimelineItem> timeline,
        List<NoteResponse> notes,
        AttemptSummary assessment,
        List<InterviewResponse> interviews
) {
}
