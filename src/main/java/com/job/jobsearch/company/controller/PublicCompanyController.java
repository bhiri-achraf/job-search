package com.job.jobsearch.company.controller;

import com.job.jobsearch.company.dto.PublicCompanyResponse;
import com.job.jobsearch.company.service.CompanyService;
import com.job.jobsearch.storage.service.StoredFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.core.io.Resource;
import java.time.Duration;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class PublicCompanyController {

    private final CompanyService companyService;

    @GetMapping("/{slug}")
    public PublicCompanyResponse findCompanyBySlug(@PathVariable String slug) {
        return companyService.getPublic(slug);
    }

    @GetMapping("/{slug}/logo")
    public ResponseEntity<Resource> logo(@PathVariable String slug) {
        StoredFileService.FileDownload file = companyService.getPublicLogo(slug);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.size())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)))
                .body(new InputStreamResource(file.stream()));
    }
}
