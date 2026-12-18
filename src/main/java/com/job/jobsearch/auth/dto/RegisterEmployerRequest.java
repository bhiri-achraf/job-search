package com.job.jobsearch.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterEmployerRequest(
        @NotBlank @Size(max = 255) @Email String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 150) String companyName
) {
    @AssertTrue(message = PasswordRules.MESSAGE)
    public boolean isPasswordStrong() {
        return PasswordRules.isStrong(password);
    }
}
