package com.job.jobsearch.candidate.service;

import com.job.jobsearch.candidate.dto.ExperienceRequest;
import com.job.jobsearch.candidate.dto.ExperienceResponse;
import com.job.jobsearch.candidate.entity.ExperienceEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.candidate.repository.ExperienceRepository;

import com.job.jobsearch.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ExperienceService {
    private final ExperienceRepository experienceRepository;
    private final CandidateProfileRepository candidateProfileRepository;


    public List<ExperienceResponse> findMine(Long userId) {
        return experienceRepository.findByCandidateUserIdOrderByStartDateDesc(userId)
                .stream()
                .map(ExperienceResponse::from)
                .toList();
    }

    @Transactional
    public ExperienceResponse create(Long userId, ExperienceRequest experienceRequest) {
        ExperienceEntity experience = new ExperienceEntity();
        experience.setCandidate(candidateProfileRepository.getReferenceById(userId));
        apply(experience,experienceRequest);
        return ExperienceResponse.from(experienceRepository.save(experience));
    }

    @Transactional
    public ExperienceResponse update(Long userId,Long id, ExperienceRequest request){
        ExperienceEntity experience = findMineOrThrow(userId,id);
        apply(experience,request);
        return ExperienceResponse.from(experience);
    }
    @Transactional
    public  void  delete(Long userId,Long id){
        experienceRepository.delete(findMineOrThrow(userId,id));
    }

    private void apply(ExperienceEntity experience, ExperienceRequest experienceRequest) {
        experience.setJobTitle(experienceRequest.jobTitle().trim());
        experience.setCompanyName(experienceRequest.companyName().trim());
        experience.setDescription(trimOrNull(experienceRequest.description()));
        experience.setStartDate(experienceRequest.startDate());
        experience.setEndDate(experienceRequest.endDate());
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ExperienceEntity findMineOrThrow(Long userId,Long id){
        return experienceRepository.findByIdAndCandidateUserId(id,userId)
                .orElseThrow(()-> new NotFoundException("Experience not found"));
    }

}
