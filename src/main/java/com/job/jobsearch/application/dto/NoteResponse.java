package com.job.jobsearch.application.dto;

import com.job.jobsearch.application.entity.ApplicationNoteEntity;
import com.job.jobsearch.user.entity.UserEntity;

import java.time.Instant;

// application/dto/NoteResponse.java
public record NoteResponse(Long id, String body, Long authorId, String authorEmail, Instant createdAt) {
    public static NoteResponse from(ApplicationNoteEntity n) {
        UserEntity author = n.getAuthor();             // null if that recruiter's account was deleted
        return new NoteResponse(
                n.getId(),
                n.getBody(),
                author == null ? null : author.getId(),
                author == null ? null : author.getEmail(),
                n.getCreatedAt()
        );
    }
}
