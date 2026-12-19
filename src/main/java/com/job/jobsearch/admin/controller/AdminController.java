package com.job.jobsearch.admin.controller;

import com.job.jobsearch.admin.dto.AdminDtos.*;
import com.job.jobsearch.admin.service.AdminService;
import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.job.dto.CategoryResponse;
import com.job.jobsearch.user.entity.UserRole;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// /api/admin/** is already ADMIN-only in SecurityConfig; the annotation says it again where you read the code
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/stats")
    public AdminStats stats() {
        return adminService.stats();
    }

    @GetMapping("/users")
    public PageResponse<AdminUserResponse> users(@RequestParam(required = false) String q,
                                                 @RequestParam(required = false) UserRole role,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return adminService.users(q, role, page, size);
    }

    @PostMapping("/users/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void block(@CurrentUserId Long adminId, @PathVariable Long id) {
        adminService.setActive(adminId, id, false);
    }

    @PostMapping("/users/{id}/unblock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@CurrentUserId Long adminId, @PathVariable Long id) {
        adminService.setActive(adminId, id, true);
    }

    @GetMapping("/companies")
    public PageResponse<AdminCompanyResponse> companies(@RequestParam(required = false) Boolean verified,
                                                        @RequestParam(required = false) String q,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        return adminService.companies(verified, q, page, size);
    }

    @PostMapping("/companies/{id}/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@PathVariable Long id) {
        adminService.setVerified(id, true);
    }

    @PostMapping("/companies/{id}/unverify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unverify(@PathVariable Long id) {
        adminService.setVerified(id, false);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return adminService.createCategory(request);
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse renameCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return adminService.renameCategory(id, request);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        adminService.deleteCategory(id);
    }

    @GetMapping("/skills")
    public List<SkillUsage> skills() {
        return adminService.skills();
    }

    @PostMapping("/skills/merge")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void mergeSkills(@Valid @RequestBody MergeSkillsRequest request) {
        adminService.mergeSkills(request);
    }
}
