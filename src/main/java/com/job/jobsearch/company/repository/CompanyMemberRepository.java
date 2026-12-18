package com.job.jobsearch.company.repository;

import com.job.jobsearch.company.entity.CompanyMemberEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// the id is the user id (@MapsId), so findById(userId) gives an employer's membership
public interface CompanyMemberRepository extends JpaRepository<CompanyMemberEntity, Long> {

    List<CompanyMemberEntity> findByCompanyId(Long companyId);
}
