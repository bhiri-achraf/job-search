package com.job.jobsearch.candidate.dto;


import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CertificationRequest(
        @NotBlank() @Size(max = 150) String name,
        @NotBlank() @Size(max = 150) String issuer,
        LocalDate issueDate,
        LocalDate expirationDate,
        @Size(max = 255) String credentialUrl
        ) {
    @AssertTrue(message = "Expiration date must be after issue date")
    public boolean isDatesInOrder(){
        return issueDate == null || expirationDate == null || !expirationDate.isBefore(issueDate);
    }
}
