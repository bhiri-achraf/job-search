package com.job.jobsearch.job.repository;

import com.job.jobsearch.job.entity.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.Locale;

public final class JobSpecs {
    private JobSpecs() {}

    // the base rule: what the public may see at all
    public static Specification<JobEntity> isPublic() {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("status"), JobStatus.PUBLISHED),
                cb.isTrue(root.get("company").get("verified")),
                cb.or(cb.isNull(root.get("closesAt")),
                        cb.greaterThan(root.get("closesAt"), Instant.now()))
        );
    }

    public static Specification<JobEntity> textContains(String q) {
        String pattern = "%" + escapeLike(q.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("description")), pattern, '\\')
        );
    }

    public static Specification<JobEntity> category(Long categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<JobEntity> workMode(WorkMode mode) {
        return (root, query, cb) -> cb.equal(root.get("workMode"), mode);
    }

    public static Specification<JobEntity> contractType(ContractType type) {
        return (root, query, cb) -> cb.equal(root.get("contractType"), type);
    }

    public static Specification<JobEntity> level(ExperienceLevel level) {
        return (root, query, cb) -> cb.equal(root.get("experienceLevel"), level);
    }

    // "pays at least X": the top of the range reaches X
    public static Specification<JobEntity> salaryAtLeast(int min) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("salaryMax"), min);
    }

    // a user typing "100%" must search for the text "100%", not "100 followed by anything"
    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
    public static Specification<JobEntity> idIs(Long id) {
        return (root, query, cb) -> cb.equal(root.get("id"), id);
    }
}
