package com.job.jobsearch.company.dto;

import com.job.jobsearch.company.entity.CompanySize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CompanyRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 100) String industry,
        CompanySize sizeRange,
        @Size(max = 255) @URL String website,
        @Size(max = 255) String address,
        @Size(max = 5000) String about
) {}
