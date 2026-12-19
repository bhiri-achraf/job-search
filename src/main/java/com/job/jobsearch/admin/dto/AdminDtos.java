package com.job.jobsearch.admin.dto;

import com.job.jobsearch.user.entity.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// the admin area's small records, kept together
public final class AdminDtos {
    private AdminDtos() {}

    public record AdminUserResponse(Long id, String email, UserRole role, boolean active, boolean demo,
                                    Instant createdAt, Instant lastLoginAt) {}

    public record AdminCompanyResponse(Long id, String name, String slug, String industry, String website,
                                       boolean verified, String ownerEmail, long jobCount, Instant createdAt) {}

    public record CategoryRequest(@NotBlank @Size(max = 100) String name) {}

    public record MergeSkillsRequest(@NotNull Long fromId, @NotNull Long intoId) {}

    public record SkillUsage(Long id, String name, long candidates, long jobs) {}

    public record AdminStats(long candidates, long employers, long companies, long companiesToVerify,
                             long publishedJobs, long applications, long interviews) {}
}
