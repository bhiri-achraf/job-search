package com.job.jobsearch.ai;

import java.util.List;

// GUIDE stage 9: {score, skills, experience, education, strengths, gaps}. Every number is 0..100.
public record ScoringResult(
        int score,
        int skills,
        int experience,
        int education,
        List<String> strengths,
        List<String> gaps,
        String scorer                    // "keyword" or the model id: who produced it
) {
}
