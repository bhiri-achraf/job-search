package com.job.jobsearch.user.entity;

import com.job.jobsearch.common.entity.BaseUpdatedAtEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

// login only: the profile is in CandidateProfileEntity or CompanyEntity
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class UserEntity extends BaseUpdatedAtEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role = UserRole.CANDIDATE;

    @Column(nullable = false)
    private boolean active = true;

    private Instant lastLoginAt;

    // a public demo account (its password is shown on the login page): read-only, see SecurityConfig
    @Column(nullable = false)
    private boolean demo = false;
}
