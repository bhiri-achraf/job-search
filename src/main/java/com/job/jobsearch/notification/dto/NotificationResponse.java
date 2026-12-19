package com.job.jobsearch.notification.dto;

import com.job.jobsearch.notification.entity.NotificationEntity;
import com.job.jobsearch.notification.entity.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String link,        // a front-end path: /candidate/applications/42
        boolean read,
        Instant createdAt
) {
    public static NotificationResponse from(NotificationEntity n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getLink(),
                n.getReadAt() != null, n.getCreatedAt());
    }
}
