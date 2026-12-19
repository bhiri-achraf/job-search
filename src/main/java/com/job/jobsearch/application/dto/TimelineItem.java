package com.job.jobsearch.application.dto;

import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.entity.ApplicationStatusHistoryEntity;

import java.time.Instant;

// one row of application_status_history
public record TimelineItem(ApplicationStatus fromStatus, ApplicationStatus toStatus, String note, Instant at) {
    public static TimelineItem from(ApplicationStatusHistoryEntity h) {
        return new TimelineItem(h.getFromStatus(), h.getToStatus(), h.getNote(), h.getCreatedAt());
    }
}
