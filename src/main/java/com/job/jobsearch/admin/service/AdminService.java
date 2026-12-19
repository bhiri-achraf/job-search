package com.job.jobsearch.admin.service;

import com.job.jobsearch.admin.dto.AdminDtos.*;
import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.ConflictException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.company.entity.CompanyEntity;
import com.job.jobsearch.company.repository.CompanyRepository;
import com.job.jobsearch.job.dto.CategoryResponse;
import com.job.jobsearch.job.entity.JobCategoryEntity;
import com.job.jobsearch.job.repository.JobCategoryRepository;
import com.job.jobsearch.skill.repository.SkillRepository;
import com.job.jobsearch.user.entity.UserEntity;
import com.job.jobsearch.user.entity.UserRole;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

// GUIDE stage 10: the admin area. The list/count screens are plain SQL (JdbcClient): they read
// across many tables and return flat rows, which is what SQL is good at.
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AdminService {

    private final JdbcClient jdbc;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobCategoryRepository categoryRepository;
    private final SkillRepository skillRepository;

    public AdminStats stats() {
        return jdbc.sql("""
                select (select count(*) from users where role = 'CANDIDATE'),
                       (select count(*) from users where role = 'EMPLOYER'),
                       (select count(*) from company),
                       (select count(*) from company where not verified),
                       (select count(*) from job where status = 'PUBLISHED'),
                       (select count(*) from application),
                       (select count(*) from interview)
                """).query((rs, i) -> new AdminStats(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4),
                rs.getLong(5), rs.getLong(6), rs.getLong(7))).single();
    }

    // ---------- users ----------

    public PageResponse<AdminUserResponse> users(String q, UserRole role, int page, int size) {
        size = Math.clamp(size, 1, 100);
        page = Math.max(page, 0);
        String like = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        String where = " where (cast(:q as text) is null or email like :q) and (cast(:role as text) is null or role = :role)";
        long total = jdbc.sql("select count(*) from users" + where)
                .param("q", like).param("role", role == null ? null : role.name()).query(Long.class).single();
        List<AdminUserResponse> items = jdbc.sql("select id, email, role, active, demo, created_at, last_login_at from users"
                        + where + " order by id desc limit :size offset :offset")
                .param("q", like).param("role", role == null ? null : role.name())
                .param("size", size).param("offset", page * size)
                .query((rs, i) -> new AdminUserResponse(rs.getLong("id"), rs.getString("email"),
                        UserRole.valueOf(rs.getString("role")), rs.getBoolean("active"), rs.getBoolean("demo"),
                        instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("last_login_at"))))
                .list();
        return new PageResponse<>(items, page, size, total, (int) Math.ceil(total / (double) size));
    }

    // a blocked user can't log in or refresh (both check users.active); the current access token ends within minutes
    @Transactional
    public void setActive(Long adminId, Long userId, boolean active) {
        if (adminId.equals(userId)) {
            throw new ConflictException("You can't block yourself");
        }
        UserEntity user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getRole() == UserRole.ADMIN) {
            throw new ConflictException("An admin can't be blocked here");
        }
        user.setActive(active);
    }

    // ---------- companies ----------

    public PageResponse<AdminCompanyResponse> companies(Boolean verified, String q, int page, int size) {
        size = Math.clamp(size, 1, 100);
        page = Math.max(page, 0);
        String like = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        String where = " where (cast(:verified as boolean) is null or c.verified = :verified)"
                + " and (cast(:q as text) is null or lower(c.name) like :q)";
        long total = jdbc.sql("select count(*) from company c" + where)
                .param("verified", verified).param("q", like).query(Long.class).single();
        List<AdminCompanyResponse> items = jdbc.sql("""
                        select c.id, c.name, c.slug, c.industry, c.website, c.verified, c.created_at,
                               (select u.email from company_member m join users u on u.id = m.user_id
                                 where m.company_id = c.id and m.member_role = 'OWNER' limit 1) as owner_email,
                               (select count(*) from job j where j.company_id = c.id) as job_count
                        from company c""" + where + " order by c.verified, c.id desc limit :size offset :offset")
                .param("verified", verified).param("q", like).param("size", size).param("offset", page * size)
                .query((rs, i) -> new AdminCompanyResponse(rs.getLong("id"), rs.getString("name"), rs.getString("slug"),
                        rs.getString("industry"), rs.getString("website"), rs.getBoolean("verified"),
                        rs.getString("owner_email"), rs.getLong("job_count"), instant(rs.getTimestamp("created_at"))))
                .list();
        return new PageResponse<>(items, page, size, total, (int) Math.ceil(total / (double) size));
    }

    // verified = its jobs can be published and are visible to the public
    @Transactional
    public void setVerified(Long companyId, boolean verified) {
        CompanyEntity company = companyRepository.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Company not found"));
        company.setVerified(verified);
    }

    // ---------- categories ----------

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("This category already exists");
        }
        JobCategoryEntity c = new JobCategoryEntity();
        c.setName(name);
        c.setSlug(uniqueSlug(name));
        return CategoryResponse.from(categoryRepository.save(c));
    }

    @Transactional
    public CategoryResponse renameCategory(Long id, CategoryRequest request) {
        JobCategoryEntity c = categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
        String name = request.name().trim();
        if (!c.getName().equalsIgnoreCase(name) && categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("This category already exists");
        }
        c.setName(name);              // the slug stays: links that use it keep working
        return CategoryResponse.from(c);
    }

    // job.category_id is ON DELETE SET NULL: the jobs stay, without a category
    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new NotFoundException("Category not found");
        }
        categoryRepository.deleteById(id);
    }

    // ---------- skills ----------

    public List<SkillUsage> skills() {
        return jdbc.sql("""
                select s.id, s.name,
                       (select count(*) from candidate_skill cs where cs.skill_id = s.id) as candidates,
                       (select count(*) from job_skill js where js.skill_id = s.id) as jobs
                from skill s order by s.name
                """).query((rs, i) -> new SkillUsage(rs.getLong("id"), rs.getString("name"),
                rs.getLong("candidates"), rs.getLong("jobs"))).list();
    }

    // "reactjs" into "react": every link moves to the kept skill, then the duplicate goes.
    // ON CONFLICT DO NOTHING: someone who had both keeps one row (the PK is (owner, skill_id)).
    @Transactional
    public void mergeSkills(MergeSkillsRequest request) {
        if (request.fromId().equals(request.intoId())) {
            throw new BadRequestException("Pick two different skills");
        }
        if (!skillRepository.existsById(request.fromId()) || !skillRepository.existsById(request.intoId())) {
            throw new NotFoundException("Skill not found");
        }
        jdbc.sql("""
                insert into candidate_skill (candidate_id, skill_id, level)
                select candidate_id, :into, level from candidate_skill where skill_id = :from
                on conflict do nothing
                """).param("into", request.intoId()).param("from", request.fromId()).update();
        jdbc.sql("""
                insert into job_skill (job_id, skill_id, required)
                select job_id, :into, required from job_skill where skill_id = :from
                on conflict do nothing
                """).param("into", request.intoId()).param("from", request.fromId()).update();
        jdbc.sql("delete from skill where id = :from").param("from", request.fromId()).update();   // cascades the old links
    }

    private String uniqueSlug(String name) {
        String base = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.isEmpty()) base = "category";
        String slug = base;
        for (int i = 2; categoryRepository.existsBySlug(slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }

    private static Instant instant(Timestamp t) {
        return t == null ? null : t.toInstant();
    }
}
