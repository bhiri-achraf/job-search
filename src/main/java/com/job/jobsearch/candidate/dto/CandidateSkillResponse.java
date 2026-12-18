package com.job.jobsearch.candidate.dto;

import com.job.jobsearch.candidate.entity.CandidateSkillEntity;

public record CandidateSkillResponse(
        Long skillId, String name, short level
) {
    public static CandidateSkillResponse from(CandidateSkillEntity cs) {
        return new CandidateSkillResponse(cs.getSkill().getId(), cs.getSkill().getName(), cs.getLevel());
    }
}
