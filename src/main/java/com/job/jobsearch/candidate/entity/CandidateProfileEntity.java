package com.job.jobsearch.candidate.entity;

import com.job.jobsearch.storage.entity.StoredFileEntity;
import com.job.jobsearch.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

// 1-1 with users: the PK is also the FK (@MapsId), so profile id = user id
@Entity
@Table(name = "candidate_profile")
@Getter
@Setter
@NoArgsConstructor
public class CandidateProfileEntity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @Column(nullable = false)
    private String fullName;

    private String headline;

    private LocalDate birthdate;

    private String location;

    private String phone;

    private String bio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "photo_file_id")
    private StoredFileEntity photoFile;

    @Column(nullable = false)
    private boolean openToWork = true;

    @UpdateTimestamp
    private Instant updatedAt;
}
