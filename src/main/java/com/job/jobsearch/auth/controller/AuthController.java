package com.job.jobsearch.auth.controller;

import com.job.jobsearch.auth.dto.LoginRequest;
import com.job.jobsearch.auth.dto.RefreshRequest;
import com.job.jobsearch.auth.dto.RegisterCandidateRequest;
import com.job.jobsearch.auth.dto.RegisterEmployerRequest;
import com.job.jobsearch.auth.dto.TokenResponse;
import com.job.jobsearch.auth.service.AuthService;
import com.job.jobsearch.common.exception.ForbiddenException;

import com.job.jobsearch.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // false on the public demo server: nobody can create an account there.
    // Checked here, not in AuthService, because the DemoSeeder creates its accounts through AuthService.
    @Value("${app.registration-open:false}")
    private boolean registrationOpen;

    private void requireRegistrationOpen() {
        if (!registrationOpen) {
            throw new ForbiddenException("Registration is closed");
        }
    }

    @PostMapping("/register/candidate")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerCandidate(@Valid @RequestBody RegisterCandidateRequest request) {
        requireRegistrationOpen();
        return authService.registerCandidate(request);
    }

    @PostMapping("/register/employer")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerEmployer(@Valid @RequestBody RegisterEmployerRequest request) {
        requireRegistrationOpen();
        return authService.registerEmployer(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request,
                               @RequestHeader(value = "User-Agent", required = false) String userAgent,
                               HttpServletRequest http) {
        return authService.login(request, userAgent, http.getRemoteAddr());
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request);
    }
}
