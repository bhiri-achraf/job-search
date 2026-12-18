package com.job.jobsearch.candidate.service;

import com.job.jobsearch.candidate.dto.CandidateSkillItem;
import com.job.jobsearch.candidate.dto.CandidateSkillResponse;
import com.job.jobsearch.candidate.dto.CandidateSkillsRequest;
import com.job.jobsearch.candidate.entity.CandidateProfileEntity;
import com.job.jobsearch.candidate.entity.CandidateSkillEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.candidate.repository.CandidateSkillRepository;
import com.job.jobsearch.skill.repository.SkillRepository;
import com.job.jobsearch.skill.entity.SkillEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CandidateSkillService {

    private final CandidateSkillRepository candidateSkillRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final SkillRepository skillRepository;

    public List<CandidateSkillResponse> findMine(Long userId) {
        return candidateSkillRepository.findByCandidateUserIdOrderBySkillNameAsc(userId)
                .stream()
                .map(CandidateSkillResponse::from)
                .toList();
    }

    @Transactional
    public List<CandidateSkillResponse> replace(Long userId, CandidateSkillsRequest request) {

        // 1. clean the names and merge duplicates ("Java" and "java " -> one "java", highest level kept)
        Map<String, Short> wanted = new LinkedHashMap<>();
        for (CandidateSkillItem item : request.skills()) {
            String name = item.name().trim().toLowerCase(Locale.ROOT);
            wanted.merge(name, item.level(), (a, b) -> (short) Math.max(a, b));
        }

        // 2. wipe my old list (one DELETE, sent right away)
        candidateSkillRepository.deleteAllOfCandidate(userId);

        // 3 + 4. find or create each skill, then link it to me with its level
        CandidateProfileEntity me = candidateProfileRepository.getReferenceById(userId);
        List<CandidateSkillEntity> links = new ArrayList<>();
        for (Map.Entry<String, Short> entry : wanted.entrySet()) {
            CandidateSkillEntity link = new CandidateSkillEntity();
            link.setCandidate(me);                       // @MapsId("candidateId") fills id.candidateId
            link.setSkill(findOrCreate(entry.getKey())); // @MapsId("skillId") fills id.skillId
            link.setLevel(entry.getValue());
            links.add(link);
        }

        // 5. insert them all, return the new list
        return candidateSkillRepository.saveAll(links).stream()
                .map(CandidateSkillResponse::from)
                .toList();
    }

    private SkillEntity findOrCreate(String name) {
        return skillRepository.findByName(name)
                .orElseGet(() -> {
                    SkillEntity skill = new SkillEntity();
                    skill.setName(name);
                    return skillRepository.save(skill);
                });
    }

}
