package com.job.jobsearch.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// no role in the body: the URL decides it (/register/candidate), so nobody can send "role": "ADMIN"
public record RegisterCandidateRequest(
        @NotBlank @Size(max = 255) @Email String email,
        // 72: BCrypt ignores everything after 72 bytes
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 150) String fullName
) {
    @AssertTrue(message = PasswordRules.MESSAGE)
    public boolean isPasswordStrong() {
        return PasswordRules.isStrong(password);
    }
}
