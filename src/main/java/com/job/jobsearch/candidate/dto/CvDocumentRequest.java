package com.job.jobsearch.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public record CvDocumentRequest(
        @NotNull MultipartFile file,
        @NotBlank @Size(max = 100) String label
) {
}
