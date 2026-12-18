package com.job.jobsearch.company.dto;

import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.company.entity.CompanySize;

public record PublicCompanyResponse(
        String name,
        String slug,
        String industry,
        CompanySize sizeRange,
        String website,
        String address,
        String about,
        String logoUrl
) {
    public static PublicCompanyResponse from(CompanyEntity company) {
        return new PublicCompanyResponse(
                company.getName(),
                company.getSlug(),
                company.getIndustry(),
                company.getSizeRange(),
                company.getWebsite(),
                company.getAddress(),
                company.getAbout(),
                company.getLogoFile() != null ? "/api/companies/" + company.getSlug() + "/logo" : null
                );
    }
}
