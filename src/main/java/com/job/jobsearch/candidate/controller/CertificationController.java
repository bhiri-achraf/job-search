package com.job.jobsearch.candidate.controller;

import com.job.jobsearch.candidate.dto.CertificationRequest;
import com.job.jobsearch.candidate.dto.CertificationResponse;
import com.job.jobsearch.candidate.service.CertificationService;

import com.job.jobsearch.auth.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/certifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class CertificationController {
    private final  CertificationService certificationService;

    @GetMapping
    public List<CertificationResponse> findMine(@CurrentUserId Long userId) {
        return certificationService.findMine(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CertificationResponse create(@CurrentUserId Long userId,@Valid @RequestBody CertificationRequest certificationRequest) {
        return certificationService.create(userId,certificationRequest);
    }
    @PutMapping("/{id}")
    public CertificationResponse update(@CurrentUserId Long userId,@PathVariable Long id, @Valid @RequestBody CertificationRequest certificationRequest) {
        return  certificationService.update(userId,id,certificationRequest);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId,@PathVariable Long id) {
        certificationService.delete(userId,id);
    }

}
