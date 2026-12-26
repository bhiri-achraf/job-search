package com.job.jobsearch.assessment.service;

import com.job.jobsearch.assessment.entity.AttemptStatus;
import com.job.jobsearch.assessment.repository.AssessmentAttemptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

// GUIDE stage 7: every minute, the attempts whose time is up are submitted for the candidate.
// The loop is here and the work in AttemptService.expire(id): a call to another bean goes through
// its proxy, so each attempt gets its own transaction (a self-call would skip @Transactional).
@Component
@RequiredArgsConstructor
@Slf4j
public class AttemptExpiryJob {

    private final AssessmentAttemptRepository attemptRepository;
    private final AttemptService attemptService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void run() {
        // not before the last answers had time to arrive
        Instant limit = Instant.now().minus(AttemptService.GRACE);
        for (Long id : attemptRepository.findIdsByStatusAndDeadlineBefore(AttemptStatus.IN_PROGRESS, limit)) {
            try {
                attemptService.expire(id);
            } catch (RuntimeException e) {
                log.warn("Could not expire attempt {}: {}", id, e.getMessage());
            }
        }
    }
}
