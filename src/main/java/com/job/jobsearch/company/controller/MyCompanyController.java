package com.job.jobsearch.company.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.company.dto.CompanyLogoRequest;
import com.job.jobsearch.company.dto.CompanyMemberResponse;
import com.job.jobsearch.company.dto.CompanyRequest;
import com.job.jobsearch.company.dto.CompanyResponse;
import com.job.jobsearch.company.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/company")
@RequiredArgsConstructor
@PreAuthorize("hasRole('EMPLOYER')")
public class MyCompanyController {
    private final CompanyService companyService;

    @GetMapping
    public CompanyResponse getMine(@CurrentUserId Long userId) {
        return companyService.getMine(userId);
    }

    @PutMapping
    public CompanyResponse update(@CurrentUserId Long userId,@Valid @RequestBody CompanyRequest companyRequest) {
        return companyService.update(userId, companyRequest);
    }
    // the team: to pick an interviewer
    @GetMapping("/members")
    public java.util.List<CompanyMemberResponse> members(@CurrentUserId Long userId) {
        return companyService.members(userId);
    }

    @PostMapping(value = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CompanyResponse uploadLogo(@CurrentUserId Long userId,
                                      @Valid @ModelAttribute CompanyLogoRequest request) {
        return companyService.uploadLogo(userId, request.file());
    }
}
