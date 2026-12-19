package com.job.jobsearch.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling        // turns on every @Scheduled method (AI worker, attempt expiry)
@Slf4j
public class AiConfig {

    // no key -> the free keyword scorer; ANTHROPIC_API_KEY in .env -> Claude
    @Bean
    public CvScorer cvScorer(@Value("${app.ai.anthropic-api-key:}") String apiKey,
                             @Value("${app.ai.model:claude-opus-5-5}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            log.info("AI scoring: keyword scorer (set ANTHROPIC_API_KEY to score with Claude)");
            return new KeywordCvScorer();
        }
        log.info("AI scoring: Claude ({})", model);
        return new ClaudeCvScorer(apiKey, model);
    }
}
