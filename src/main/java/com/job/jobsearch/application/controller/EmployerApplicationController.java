package com.job.jobsearch.application.controller;

import com.job.jobsearch.application.dto.ChangeStatusRequest;
import com.job.jobsearch.application.dto.EmployerApplicationDetailResponse;
import com.job.jobsearch.application.dto.EmployerApplicationResponse;
import com.job.jobsearch.application.dto.NoteRequest;
import com.job.jobsearch.application.dto.NoteResponse;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.service.ApplicationDetailService;
import com.job.jobsearch.application.service.ApplicationNoteService;
import com.job.jobsearch.application.service.ApplicationService;
import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.common.web.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@PreAuthorize("hasRole('EMPLOYER')")
@RequiredArgsConstructor
public class EmployerApplicationController {
    private final ApplicationService applicationService;
    private final ApplicationNoteService applicationNoteService;
    private final ApplicationDetailService applicationDetailService;

    // one application: candidate profile, AI breakdown, timeline, notes, test, interviews
    @GetMapping("/api/applications/{id}")
    public EmployerApplicationDetailResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return applicationDetailService.forRecruiter(userId, id);
    }

    @GetMapping("/api/me/jobs/{jobId}/applications")
    public PageResponse<EmployerApplicationResponse> findForJob(
            @CurrentUserId Long userId,
            @PathVariable Long jobId,
            @RequestParam(required = false)ApplicationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
            ){
        return  applicationService.findForJob(userId, jobId, status, page, size, sort);
    }

    @PostMapping("/api/me/applications/{id}/status")
    public EmployerApplicationResponse changeStatus(@CurrentUserId Long userId,
                                                    @PathVariable Long id,
                                                    @Valid @RequestBody ChangeStatusRequest request) {
        return applicationService.changeStatus(userId, id, request);
    }

    @GetMapping("/api/me/applications/{id}/notes")
    public List<NoteResponse> notes(@CurrentUserId Long userId, @PathVariable Long id) {
        return applicationNoteService.findAll(userId, id);
    }

    @PostMapping("/api/me/applications/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse addNote(@CurrentUserId Long userId, @PathVariable Long id,
                                @Valid @RequestBody NoteRequest request) {
        return applicationNoteService.add(userId, id, request);
    }
}
