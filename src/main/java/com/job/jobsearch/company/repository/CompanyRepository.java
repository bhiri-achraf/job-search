package com.job.jobsearch.company.repository;

import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.company.entity.CompanySize;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<CompanyEntity, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<CompanyEntity> {

    Optional<CompanyEntity> findByName(String name);

    Optional<CompanyEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);

    // many companies can have the same size: a list, not an Optional
    List<CompanyEntity> findBySizeRange(CompanySize size);

    // "VerifiedTrue" already means verified = true: no extra parameter
    Optional<CompanyEntity> findBySlugAndVerifiedTrue(String slug);

    boolean existsBySlugAndVerifiedTrue(String slug);
}
