package com.job.jobsearch.ai;

import java.util.List;

// everything a scorer may look at: plain data, no entities (the scorer runs outside any transaction)
public record ScoringInput(
        String jobTitle,
        String jobDescription,
        String experienceLevel,          // JUNIOR / MID / SENIOR / LEAD, or null
        List<JobSkill> jobSkills,
        String cvText,                   // extracted by PDFBox when the CV was uploaded
        String headline,
        List<String> candidateSkills,
        List<Experience> experiences,
        List<String> educations          // "Master, Computer science, ENSI"
) {
    public record JobSkill(String name, boolean required) {}

    public record Experience(String title, String company, double years) {}
}
