package com.job.jobsearch.candidate.dto;

import java.util.List;

// What a recruiter sees of a candidate who applied to their company (GET /api/candidates/{id},
// and inside the application detail). No birthdate: not needed to judge an application.
public record CandidateView(
        Long id,
        String fullName,
        String email,
        String headline,
        String location,
        String phone,
        String bio,
        boolean openToWork,
        List<CandidateSkillResponse> skills,
        List<ExperienceResponse> experiences,
        List<EducationResponse> educations,
        List<CertificationResponse> certifications
) {
}
