package com.job.jobsearch.candidate.service;

import com.job.jobsearch.candidate.dto.CandidateProfileRequest;
import com.job.jobsearch.candidate.dto.CandidateProfileResponse;
import com.job.jobsearch.candidate.entity.CandidateProfileEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;

import com.job.jobsearch.common.exception.NotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CandidateProfileService {
    private final CandidateProfileRepository candidateProfileRepository;



    public CandidateProfileResponse findById(Long userId) {
        return CandidateProfileResponse.from(findOrThrow(userId));
    }

    @Transactional
    public CandidateProfileResponse update(Long userId, CandidateProfileRequest request) {
        CandidateProfileEntity profile = findOrThrow(userId);
        apply(profile, request);
        return CandidateProfileResponse.from(profile);
    }

    private CandidateProfileEntity findOrThrow(Long id){
        return candidateProfileRepository.findById(id).orElseThrow(()->new NotFoundException("Candidate Not Found"));
    }


    private void apply(CandidateProfileEntity profile, CandidateProfileRequest request) {
        profile.setFullName(request.fullName().trim());
        profile.setHeadline(trimOrNull(request.headline()));
        profile.setBirthdate(request.birthDate());
        profile.setLocation(trimOrNull(request.location()));
        profile.setPhone(trimOrNull(request.phone()));
        profile.setBio(trimOrNull(request.bio()));
        profile.setOpenToWork(request.openToWork());
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
