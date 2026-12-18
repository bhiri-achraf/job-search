package com.job.jobsearch.auth.dto;

// shared by both register requests (and later "change password")
public final class PasswordRules {

    public static final String MESSAGE =
            "Password must contain a lower-case letter, an upper-case letter, a digit and a special character";

    private PasswordRules() {
    }

    public static boolean isStrong(String password) {
        return password != null
                && password.matches(".*[a-z].*")
                && password.matches(".*[A-Z].*")
                && password.matches(".*\\d.*")
                && password.matches(".*[^a-zA-Z0-9].*");
    }
}
