package com.job.jobsearch.job.service;

import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.common.web.Paging;
import com.job.jobsearch.job.dto.JobSearchFilter;
import com.job.jobsearch.job.dto.PublicJobResponse;
import com.job.jobsearch.job.dto.PublicJobSummaryResponse;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.repository.JobRepository;
import com.job.jobsearch.job.repository.JobSkillRepository;
import com.job.jobsearch.job.repository.JobSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class JobSearchService {
    private static final Map<String, String> SORTABLE = Map.of(
            "publishedAt", "publishedAt",
            "salaryMax", "salaryMax"
    );

    private final JobRepository jobRepository;
    private final JobSkillRepository jobSkillRepository;

    public PageResponse<PublicJobSummaryResponse> search(JobSearchFilter f, int page, int size, String sort) {
        Specification<JobEntity> spec = JobSpecs.isPublic();
        if (f.q() != null && !f.q().isBlank()) spec = spec.and(JobSpecs.textContains(f.q()));
        if (f.categoryId() != null)            spec = spec.and(JobSpecs.category(f.categoryId()));
        if (f.workMode() != null)              spec = spec.and(JobSpecs.workMode(f.workMode()));
        if (f.contractType() != null)          spec = spec.and(JobSpecs.contractType(f.contractType()));
        if (f.level() != null)                 spec = spec.and(JobSpecs.level(f.level()));
        if (f.salaryMin() != null)             spec = spec.and(JobSpecs.salaryAtLeast(f.salaryMin()));

        Pageable pageable = Paging.of(page, size, sort, SORTABLE, Sort.by(Sort.Direction.DESC, "publishedAt"));
        return PageResponse.from(jobRepository.findAll(spec, pageable).map(PublicJobSummaryResponse::from));
    }

    // GET /api/jobs/{id}
    public PublicJobResponse getPublic(Long id) {
        JobEntity job = jobRepository.findOne(JobSpecs.isPublic().and(JobSpecs.idIs(id)))
                .orElseThrow(() -> new NotFoundException("Job not found"));
        return PublicJobResponse.from(job, jobSkillRepository.findByJobIdOrderBySkillNameAsc(id));
    }

}
