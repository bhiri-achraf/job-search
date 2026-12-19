package com.job.jobsearch.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

// The free scorer: compares the job's skills with the candidate's skills and CV text,
// years of experience with the level, and whether there is any education.
// Not "AI", but explainable, instant, and good enough to rank a pile of applications.
public class KeywordCvScorer implements CvScorer {

    @Override
    public ScoringResult score(ScoringInput in) {
        String cv = (in.cvText() == null ? "" : in.cvText()).toLowerCase(Locale.ROOT);
        Set<String> mine = in.candidateSkills().stream().map(s -> s.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        List<String> strengths = new ArrayList<>();
        List<String> gaps = new ArrayList<>();

        // skills: a required skill counts double
        int skills;
        if (in.jobSkills().isEmpty()) {
            skills = 60;
        } else {
            double total = 0, got = 0;
            for (ScoringInput.JobSkill s : in.jobSkills()) {
                double weight = s.required() ? 2 : 1;
                total += weight;
                String name = s.name().toLowerCase(Locale.ROOT);
                if (mine.contains(name) || containsWord(cv, name)) {
                    got += weight;
                    if (s.required()) strengths.add("Has " + s.name());
                } else if (s.required()) {
                    gaps.add("No sign of " + s.name());
                }
            }
            skills = (int) Math.round(got * 100 / total);
        }

        // experience: years against what the level usually means
        double years = in.experiences().stream().mapToDouble(ScoringInput.Experience::years).sum();
        double needed = switch (in.experienceLevel() == null ? "" : in.experienceLevel()) {
            case "JUNIOR" -> 0.5;
            case "MID" -> 2;
            case "SENIOR" -> 5;
            case "LEAD" -> 8;
            default -> 1;
        };
        int experience = (int) Math.round(Math.min(100, years / needed * 100));
        if (years >= needed) strengths.add(String.format(Locale.ROOT, "%.1f years of experience", years));
        else if (in.experienceLevel() != null) gaps.add(String.format(Locale.ROOT, "%.1f years, the level asks for about %.0f", years, needed));

        // education
        int education;
        if (!in.educations().isEmpty()) {
            String all = String.join(" ", in.educations()).toLowerCase(Locale.ROOT);
            education = all.matches(".*(master|engineer|ingénieur|phd|doctor).*") ? 100 : 80;
        } else {
            education = cv.matches("(?s).*(university|bachelor|master|degree|licence|diploma).*") ? 65 : 40;
        }

        int score = (int) Math.round(skills * 0.6 + experience * 0.25 + education * 0.15);
        return new ScoringResult(score, skills, experience, education,
                strengths.stream().limit(5).toList(), gaps.stream().limit(5).toList(), "keyword");
    }

    // "java" must not match "javascript": letters/digits around the word mean it's another word
    private static boolean containsWord(String text, String word) {
        int from = 0;
        while ((from = text.indexOf(word, from)) >= 0) {
            boolean startOk = from == 0 || !Character.isLetterOrDigit(text.charAt(from - 1));
            int end = from + word.length();
            boolean endOk = end >= text.length() || !Character.isLetterOrDigit(text.charAt(end));
            if (startOk && endOk) return true;
            from = end;
        }
        return false;
    }
}
