package com.job.jobsearch.application.entity;

import java.util.Set;

// allowed moves: GUIDE.md A3 rule 2 (you add canMoveTo() in stage 5)
public enum ApplicationStatus {
    SUBMITTED, SHORTLISTED, ASSESSMENT, INTERVIEW, OFFER, HIRED, REJECTED, WITHDRAWN;
    public Set<ApplicationStatus> nextAllowed() {
        return switch (this) {
            case SUBMITTED   -> Set.of(SHORTLISTED, REJECTED, WITHDRAWN);
            case SHORTLISTED -> Set.of(ASSESSMENT, INTERVIEW, REJECTED, WITHDRAWN);
            case ASSESSMENT  -> Set.of(INTERVIEW, REJECTED, WITHDRAWN);
            case INTERVIEW   -> Set.of(OFFER, REJECTED, WITHDRAWN);
            case OFFER       -> Set.of(HIRED, REJECTED, WITHDRAWN);
            case HIRED, REJECTED, WITHDRAWN -> Set.of();
        };
    }
    public boolean canMoveTo(ApplicationStatus next) {
        return nextAllowed().contains(next);
    }

    public boolean isFinal() {
        return nextAllowed().isEmpty();
    }
}
