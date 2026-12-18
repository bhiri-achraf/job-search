package com.job.jobsearch.auth.dto;

import com.job.jobsearch.auth.entity.RefreshTokenEntity;

import java.time.Instant;

public record SessionResponse(
        Long id,
        Instant createdAt
) {
    public static SessionResponse from(RefreshTokenEntity session) {
        return new SessionResponse(
                session.getId(),
                session.getCreatedAt()
        );
    }
}
