package com.job.jobsearch.ai;

// One interface, two implementations: KeywordCvScorer (local, free, the default) and ClaudeCvScorer
// (when an API key is configured). Tests can plug in a fake (GUIDE stage 9).
public interface CvScorer {

    ScoringResult score(ScoringInput input);
}
