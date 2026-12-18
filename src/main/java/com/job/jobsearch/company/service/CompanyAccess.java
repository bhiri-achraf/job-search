package com.job.jobsearch.company.service;

import com.job.jobsearch.common.exception.ForbiddenException;
import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.entity.MemberRole;
import com.job.jobsearch.company.repository.CompanyMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CompanyAccess {
    private final CompanyMemberRepository companyMemberRepository;

    public CompanyMemberEntity membershipOf(Long userId){
        return companyMemberRepository.findById(userId)
                .orElseThrow(()->new ForbiddenException("you are not a member of a company"));
    }
    public CompanyMemberEntity ownerOf(Long userId){
        CompanyMemberEntity member = membershipOf(userId);
        if(member.getMemberRole() != MemberRole.OWNER){
            throw new ForbiddenException("Only the company owner can do this");
        }
        return member;
    }
}
