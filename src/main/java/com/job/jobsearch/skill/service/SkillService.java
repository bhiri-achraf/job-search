package com.job.jobsearch.skill.service;

import com.job.jobsearch.skill.entity.SkillEntity;
import com.job.jobsearch.skill.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SkillService {
    private  final SkillRepository skillRepository;

    public static String normalize(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public SkillEntity findOrCreate(String normalizedName) {
        return skillRepository.findByName(normalizedName)
                .orElseGet(() -> {
                    SkillEntity skill = new SkillEntity();
                    skill.setName(normalizedName);
                    return skillRepository.save(skill);
                });
    }


}
