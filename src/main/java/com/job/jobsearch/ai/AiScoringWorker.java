package com.job.jobsearch.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Optional;

// GUIDE stage 9: every 10 s (after the previous run ENDS: fixedDelay, so runs never overlap),
// score up to 10 PENDING applications. The scorer call happens outside any transaction:
// a slow LLM call must not hold a database connection.
@Component
@RequiredArgsConstructor
@Slf4j
public class AiScoringWorker {

    private final AiScoringService scoringService;
    private final CvScorer scorer;

    @Scheduled(fixedDelay = 10_000, initialDelay = 5_000)
    public void run() {
        for (Long id : scoringService.pendingIds()) {
            try {
                Optional<ScoringInput> input = scoringService.prepare(id);
                if (input.isEmpty()) continue;
                ScoringResult result = scorer.score(input.get());
                scoringService.save(id, result);
            } catch (RuntimeException e) {
                log.warn("AI scoring failed for application {}: {}", id, e.getMessage());
                try {
                    scoringService.fail(id);
                } catch (RuntimeException ignored) {
                    // the next run tries again
                }
            }
        }
    }
}
