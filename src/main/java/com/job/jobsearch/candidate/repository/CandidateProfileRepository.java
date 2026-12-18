package com.job.jobsearch.candidate.repository;

import com.job.jobsearch.candidate.entity.CandidateProfileEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateProfileRepository extends JpaRepository<CandidateProfileEntity, Long> {


}
