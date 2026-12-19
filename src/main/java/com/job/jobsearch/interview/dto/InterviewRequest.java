package com.job.jobsearch.interview.dto;

import com.job.jobsearch.interview.entity.InterviewMode;
import com.job.jobsearch.interview.entity.MeetingProvider;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.time.Instant;

// The rules between fields (VIDEO needs a link, ONSITE an address) are checked in InterviewService,
// the same ones as the chk_interview_mode constraint in V12
public record InterviewRequest(
        @NotNull @Future Instant scheduledAt,
        @Min(10) @Max(480) Integer durationMinutes,       // null = 45
        @NotNull InterviewMode mode,
        MeetingProvider provider,
        @URL @Size(max = 500) String meetingUrl,
        @Size(max = 255) String location,
        Long interviewerId                                // null = me
) {
}
