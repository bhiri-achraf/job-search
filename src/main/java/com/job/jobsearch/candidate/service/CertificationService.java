package com.job.jobsearch.candidate.service;

import com.job.jobsearch.candidate.dto.CertificationRequest;
import com.job.jobsearch.candidate.dto.CertificationResponse;
import com.job.jobsearch.candidate.entity.CertificationEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.candidate.repository.CertificationRepository;

import com.job.jobsearch.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CertificationService {
    private final CertificationRepository certificationRepository;
    private final CandidateProfileRepository candidateProfileRepository;

    public List<CertificationResponse> findMine(Long userId){
        return certificationRepository.findByCandidateUserIdOrderByIssueDateDesc(userId)
                .stream()
                .map(CertificationResponse::from)
                .toList();
    }

    @Transactional
    public CertificationResponse create(Long userId, CertificationRequest certificationRequest){
        CertificationEntity certificationEntity = new CertificationEntity();
        certificationEntity.setCandidate(candidateProfileRepository.getReferenceById(userId));
        apply(certificationEntity,certificationRequest);
        return  CertificationResponse.from(certificationRepository.save(certificationEntity));
    }
    @Transactional
    public CertificationResponse update(Long userId, Long id,CertificationRequest certificationRequest){
        CertificationEntity certificationEntity = findMineOrThrow(userId,id);
        apply(certificationEntity,certificationRequest);
        return  CertificationResponse.from(certificationEntity);
    }
    @Transactional
    public void delete(Long userId, Long id){
        certificationRepository.delete(findMineOrThrow(userId,id));
    }

    private void apply(CertificationEntity certificationEntity, CertificationRequest certificationRequest){
        certificationEntity.setName(certificationRequest.name().trim());
        certificationEntity.setIssuer(certificationRequest.issuer().trim());
        certificationEntity.setIssueDate(certificationRequest.issueDate());
        certificationEntity.setExpirationDate(certificationRequest.expirationDate());
        certificationEntity.setCredentialUrl(trimOrNull(certificationRequest.credentialUrl()));
    }

    private CertificationEntity findMineOrThrow(Long userId,Long id){
        return certificationRepository.findByIdAndCandidateUserId(id,userId).orElseThrow(()-> new NotFoundException("Certification Not Found"));
    }
    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
