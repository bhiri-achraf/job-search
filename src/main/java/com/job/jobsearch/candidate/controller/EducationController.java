package com.job.jobsearch.candidate.controller;

import com.job.jobsearch.candidate.dto.EducationRequest;
import com.job.jobsearch.candidate.dto.EducationResponse;
import com.job.jobsearch.candidate.service.EducationService;

import com.job.jobsearch.auth.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/educations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class EducationController {
    private final EducationService educationService;

    @GetMapping
    public List<EducationResponse> findMine(@CurrentUserId Long userId) {
        return educationService.findMine(userId);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EducationResponse create(@CurrentUserId Long userId,@Valid @RequestBody EducationRequest educationRequest) {
        return educationService.create(userId,educationRequest);
    }
    @PutMapping("/{id}")
    public EducationResponse update(@CurrentUserId Long userId,@PathVariable Long id, @Valid @RequestBody EducationRequest educationRequest){
        return educationService.update(userId,id, educationRequest);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long id){
        educationService.delete(userId,id);
    }
}
