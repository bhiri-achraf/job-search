package com.job.jobsearch.job.dto;

import com.job.jobsearch.job.entity.JobSkillEntity;

public record JobSkillResponse(
        Long skillId,
        String name,
        boolean required
) {
    public static JobSkillResponse from(JobSkillEntity js) {
        return new JobSkillResponse(
                js.getSkill().getId(),
                js.getSkill().getName(),
                js.isRequired()
        );
    }
}
