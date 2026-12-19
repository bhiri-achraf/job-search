package com.job.jobsearch.interview.dto;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.interview.entity.InterviewEntity;
import com.job.jobsearch.interview.entity.InterviewMode;
import com.job.jobsearch.interview.entity.InterviewStatus;
import com.job.jobsearch.interview.entity.MeetingProvider;

import java.time.Instant;

public record InterviewResponse(
        Long id,
        Long applicationId,
        Long jobId,
        String jobTitle,
        String companyName,
        String candidateName,
        Instant scheduledAt,
        int durationMinutes,
        InterviewMode mode,
        MeetingProvider provider,
        String meetingUrl,
        String location,
        InterviewStatus status,
        String interviewerEmail,
        String feedback,            // recruiters only: null in the candidate's view
        Short rating                // recruiters only
) {
    public static InterviewResponse forRecruiter(InterviewEntity i) {
        return from(i, true);
    }

    public static InterviewResponse forCandidate(InterviewEntity i) {
        return from(i, false);
    }

    private static InterviewResponse from(InterviewEntity i, boolean recruiter) {
        ApplicationEntity a = i.getApplication();
        return new InterviewResponse(i.getId(), a.getId(), a.getJob().getId(), a.getJob().getTitle(),
                a.getJob().getCompany().getName(), a.getCandidate().getFullName(), i.getScheduledAt(),
                i.getDurationMinutes(), i.getMode(), i.getProvider(), i.getMeetingUrl(), i.getLocation(),
                i.getStatus(), i.getInterviewer() == null ? null : i.getInterviewer().getEmail(),
                recruiter ? i.getFeedback() : null, recruiter ? i.getRating() : null);
    }
}
