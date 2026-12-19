package com.job.jobsearch.company.dto;

import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.entity.MemberRole;

public record CompanyMemberResponse(Long userId, String email, MemberRole memberRole, String jobTitle) {
    public static CompanyMemberResponse from(CompanyMemberEntity m) {
        return new CompanyMemberResponse(m.getUserId(), m.getUser().getEmail(), m.getMemberRole(), m.getJobTitle());
    }
}
