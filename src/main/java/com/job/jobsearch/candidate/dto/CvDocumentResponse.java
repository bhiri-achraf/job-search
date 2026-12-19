package com.job.jobsearch.candidate.dto;

import com.job.jobsearch.candidate.entity.CvDocumentEntity;

import java.time.Instant;

public record CvDocumentResponse(
        Long id,
        String label,
        String originalName,   // from stored_file: "Achraf_CV_EN.pdf"
        String contentType,
        long sizeBytes,
        boolean isDefault,
        String fileUrl,        // "/api/files/12": the download, the owner may always read it
        Instant createdAt
) {
    public static CvDocumentResponse from(CvDocumentEntity cv) {
        return new CvDocumentResponse(
                cv.getId(),
                cv.getLabel(),
                cv.getFile().getOriginalName(),
                cv.getFile().getContentType(),
                cv.getFile().getSizeBytes(),
                cv.isDefaultCv(),          // the entity field is defaultCv (column is_default)
                "/api/files/" + cv.getFile().getId(),
                cv.getCreatedAt()
        );
    }
}
