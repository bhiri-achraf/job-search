package com.job.jobsearch.company.dto;

import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.company.entity.CompanySize;
import com.job.jobsearch.company.entity.MemberRole;

public record CompanyResponse(
        Long id,
        String name,
        String slug,
        String industry,
        CompanySize sizeRange,
        String website,
        String address,
        String about,
        boolean hasLogo,
        boolean verified,
        MemberRole memberRole       // OWNER or RECRUITER: the front shows "Edit" only to owners
) {
    public static CompanyResponse from(CompanyEntity company, MemberRole memberRole) {
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getSlug(),
                company.getIndustry(),
                company.getSizeRange(),
                company.getWebsite(),
                company.getAddress(),
                company.getAbout(),
                company.getLogoFile() != null,
                company.isVerified(),
                memberRole
        );
    }
}
