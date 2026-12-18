package com.job.jobsearch.candidate.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.candidate.dto.CandidateSkillResponse;
import com.job.jobsearch.candidate.dto.CandidateSkillsRequest;
import com.job.jobsearch.candidate.service.CandidateSkillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/skills")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class CandidateSkillController {
    private final CandidateSkillService candidateSkillService;

    @GetMapping
    public List<CandidateSkillResponse> findMine(@CurrentUserId Long userId) {
        return candidateSkillService.findMine(userId);
    }

    @PutMapping
    public List<CandidateSkillResponse> replace(@CurrentUserId Long userId,
                                                @Valid @RequestBody CandidateSkillsRequest request) {
        return candidateSkillService.replace(userId, request);
    }

}
