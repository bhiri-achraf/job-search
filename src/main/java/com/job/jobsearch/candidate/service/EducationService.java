package com.job.jobsearch.candidate.service;

import com.job.jobsearch.candidate.dto.EducationRequest;
import com.job.jobsearch.candidate.dto.EducationResponse;
import com.job.jobsearch.candidate.entity.EducationEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.candidate.repository.EducationRepository;

import com.job.jobsearch.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EducationService {
    private final EducationRepository educationRepository;
    private final CandidateProfileRepository candidateProfileRepository;

    public List<EducationResponse> findMine(Long userId) {
        return educationRepository.findByCandidateUserIdOrderByStartDateDesc(userId)
                .stream().map(EducationResponse::from).toList();
    }


    @Transactional
    public EducationResponse create(Long userId,EducationRequest educationRequest) {
      EducationEntity education =new EducationEntity();
      education.setCandidate(candidateProfileRepository.getReferenceById(userId));
      apply(education,educationRequest);
      return EducationResponse.from(educationRepository.save(education));
    }
    @Transactional
    public EducationResponse update(Long userId,Long id,EducationRequest educationRequest) {
        EducationEntity education =findMineOrThrow(userId,id);
        apply(education,educationRequest);
        return EducationResponse.from(education);
    }
    @Transactional
    public void delete(Long userId, Long id){
        educationRepository.delete(findMineOrThrow(userId,id));
    }


    private void apply(EducationEntity education,EducationRequest educationRequest) {
        education.setDegree(educationRequest.degree().trim());
        education.setFieldOfStudy(trimOrNull(educationRequest.fieldOfStudy()));
        education.setInstitution(educationRequest.institution().trim());
        education.setStartDate(educationRequest.startDate());
        education.setEndDate(educationRequest.endDate());
    }
    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private EducationEntity findMineOrThrow(Long userId, Long id) {
        return educationRepository.findByIdAndCandidateUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Education Not Found"));
    }






}
