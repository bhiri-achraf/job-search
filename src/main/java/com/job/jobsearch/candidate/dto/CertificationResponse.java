package com.job.jobsearch.candidate.dto;

import com.job.jobsearch.candidate.entity.CertificationEntity;

import java.time.LocalDate;

public record CertificationResponse(
        long id,
        String name,
        String issuer,
        LocalDate issueDate,
        LocalDate expirationDate,
        String credentialUrl
) {
    public static CertificationResponse from(CertificationEntity certificate) {
        return new CertificationResponse(
                certificate.getId(),
                certificate.getName(),
                certificate.getIssuer(),
                certificate.getIssueDate(),
                certificate.getExpirationDate(),
                certificate.getCredentialUrl()
        );
    }
}
