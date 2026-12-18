package com.job.jobsearch.candidate.controller;

import com.job.jobsearch.candidate.dto.ExperienceRequest;
import com.job.jobsearch.candidate.dto.ExperienceResponse;
import com.job.jobsearch.candidate.service.ExperienceService;

import com.job.jobsearch.auth.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/experiences")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class ExperienceController {

    private final ExperienceService experienceService;

    @GetMapping
    public List<ExperienceResponse> findMine(@CurrentUserId Long userId) {
        return experienceService.findMine(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExperienceResponse create(@CurrentUserId Long userId,@Valid @RequestBody ExperienceRequest experienceRequest) {
        return experienceService.create(userId, experienceRequest);
    }

    @PutMapping("/{id}")
    public ExperienceResponse update(@CurrentUserId Long userId,@PathVariable Long id,@Valid @RequestBody ExperienceRequest experienceRequest) {
        return experienceService.update(userId, id, experienceRequest);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId,@PathVariable Long id) {
        experienceService.delete(userId, id);
    }
}
