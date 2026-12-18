package com.job.jobsearch.user.dto;

import com.job.jobsearch.user.entity.UserEntity;
import com.job.jobsearch.user.entity.UserRole;

import java.time.Instant;

public record UserResponse(
        Long id ,
        String email,
        UserRole role,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(UserEntity user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
