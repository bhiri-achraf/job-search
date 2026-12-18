package com.job.jobsearch.interview.entity;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.common.entity.BaseUpdatedAtEntity;
import com.job.jobsearch.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "interview")
@Getter
@Setter
@NoArgsConstructor
public class InterviewEntity extends BaseUpdatedAtEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private ApplicationEntity application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scheduled_by")
    private UserEntity scheduledBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interviewer_id")
    private UserEntity interviewer;

    @Column(nullable = false)
    private Instant scheduledAt;

    @Column(nullable = false)
    private int durationMinutes = 45;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterviewMode mode;

    // required when VIDEO
    @Enumerated(EnumType.STRING)
    private MeetingProvider provider;

    // required when VIDEO
    private String meetingUrl;

    // required when ONSITE
    private String location;

    // id in Google Calendar / Zoom, later
    private String externalEventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterviewStatus status = InterviewStatus.SCHEDULED;

    private String feedback;

    // 1..5, only when COMPLETED
    private Short rating;

    @Version
    @Column(nullable = false)
    private int lockVersion;
}
