package com.job.jobsearch.job.controller;

import com.job.jobsearch.job.dto.CategoryResponse;
import com.job.jobsearch.job.repository.JobCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// public (SecurityConfig): the search filter and the job form both need the list
@RestController
@RequiredArgsConstructor
public class CategoryController {

    private final JobCategoryRepository categoryRepository;

    @GetMapping("/api/categories")
    public List<CategoryResponse> list() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }
}
