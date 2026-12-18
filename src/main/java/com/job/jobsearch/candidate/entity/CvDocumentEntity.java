package com.job.jobsearch.candidate.entity;

import com.job.jobsearch.common.entity.BaseEntity;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cv_document")
@Getter
@Setter
@NoArgsConstructor
public class CvDocumentEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id")
    private CandidateProfileEntity candidate;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", unique = true)
    private StoredFileEntity file;

    // "CV English"
    @Column(nullable = false)
    private String label;

    // at most one per candidate (partial unique index in V7)
    @Column(name = "is_default", nullable = false)
    private boolean defaultCv = false;

    // filled by PDFBox, read by the AI scoring
    private String extractedText;
}
