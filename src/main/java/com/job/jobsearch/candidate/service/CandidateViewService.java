package com.job.jobsearch.candidate.service;

import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.candidate.dto.*;
import com.job.jobsearch.candidate.entity.CandidateProfileEntity;
import com.job.jobsearch.candidate.repository.*;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.service.CompanyAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// a candidate's profile as a RECRUITER sees it
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CandidateViewService {

    private final CandidateProfileRepository profileRepository;
    private final CandidateSkillRepository skillRepository;
    private final ExperienceRepository experienceRepository;
    private final EducationRepository educationRepository;
    private final CertificationRepository certificationRepository;
    private final ApplicationRepository applicationRepository;
    private final CompanyAccess companyAccess;

    // GET /api/candidates/{id}: 404 unless they applied to one of MY company's jobs (no browsing all candidates)
    public CandidateView forRecruiter(Long recruiterId, Long candidateId) {
        Long companyId = companyAccess.membershipOf(recruiterId).getCompany().getId();
        if (!applicationRepository.existsByCandidateUserIdAndJobCompanyId(candidateId, companyId)) {
            throw new NotFoundException("Candidate not found");
        }
        return view(candidateId);
    }

    // the caller already checked access (the application detail)
    public CandidateView view(Long candidateId) {
        CandidateProfileEntity p = profileRepository.findById(candidateId)
                .orElseThrow(() -> new NotFoundException("Candidate not found"));
        return new CandidateView(p.getUserId(), p.getFullName(), p.getUser().getEmail(), p.getHeadline(),
                p.getLocation(), p.getPhone(), p.getBio(), p.isOpenToWork(),
                skillRepository.findByCandidateUserIdOrderBySkillNameAsc(candidateId).stream().map(CandidateSkillResponse::from).toList(),
                experienceRepository.findByCandidateUserIdOrderByStartDateDesc(candidateId).stream().map(ExperienceResponse::from).toList(),
                educationRepository.findByCandidateUserIdOrderByStartDateDesc(candidateId).stream().map(EducationResponse::from).toList(),
                certificationRepository.findByCandidateUserIdOrderByIssueDateDesc(candidateId).stream().map(CertificationResponse::from).toList());
    }
}
