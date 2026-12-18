package com.job.jobsearch.company.dto;

import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

public record CompanyLogoRequest(
        @NotNull MultipartFile file
) {
}
