package com.job.jobsearch.candidate.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.candidate.dto.CvDocumentRequest;
import com.job.jobsearch.candidate.dto.CvDocumentResponse;
import com.job.jobsearch.candidate.service.CvDocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/cvs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class CvDocumentController {
    private final CvDocumentService cvDocumentService;

    @GetMapping
    public List<CvDocumentResponse> findMine(@CurrentUserId Long userId) {
        return cvDocumentService.findMine(userId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CvDocumentResponse upload(@CurrentUserId Long userId,
                                     @Valid @ModelAttribute CvDocumentRequest request) {
        return cvDocumentService.upload(userId, request.file(), request.label());
    }

    @PutMapping("/{id}/default")
    public CvDocumentResponse makeDefault(@CurrentUserId Long userId, @PathVariable Long id) {
        return cvDocumentService.makeDefault(userId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long id) {
        cvDocumentService.delete(userId, id);
    }

}
