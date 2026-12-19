package com.job.jobsearch.job.service;

import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.ConflictException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.common.web.Paging;
import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.job.dto.JobRequest;
import com.job.jobsearch.job.dto.JobResponse;
import com.job.jobsearch.job.dto.JobSkillItem;
import com.job.jobsearch.job.dto.JobSummaryResponse;
import com.job.jobsearch.job.entity.JobCategoryEntity;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.entity.JobSkillEntity;
import com.job.jobsearch.job.entity.JobStatus;
import com.job.jobsearch.job.repository.JobCategoryRepository;
import com.job.jobsearch.job.repository.JobRepository;
import com.job.jobsearch.job.repository.JobSkillRepository;
import com.job.jobsearch.skill.repository.SkillRepository;
import com.job.jobsearch.skill.service.SkillService;
import com.job.jobsearch.user.repository.UserRepository;
import com.job.jobsearch.assessment.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class JobService {
    private static final Map<String,String> SORTABLE = Map.of(
            "createdAt", "createdAt",
            "publishedAt", "publishedAt",
            "title", "title"
    );
    private final JobRepository jobRepository;
    private final JobSkillRepository jobSkillRepository;
    private final JobCategoryRepository jobCategoryRepository;
    private final UserRepository userRepository;
    private final CompanyAccess companyAccess;
    private final SkillService skillService;
    private final AssessmentService assessmentService;



    public JobResponse getMine(Long userId, Long jobId) {
        JobEntity job = findMineOrThrow(userId, jobId);
        return JobResponse.from(job, jobSkillRepository.findByJobIdOrderBySkillNameAsc(job.getId()));
    }

    public PageResponse<JobSummaryResponse> findMine(Long userId, JobStatus status,int page, int size,String sort){
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        Pageable pageable = Paging.of(page,size,sort,SORTABLE, Sort.by(Sort.Direction.DESC,"createdAt"));

        Page<JobEntity> jobs = (status == null)
                ? jobRepository.findByCompanyId(companyId, pageable)
                : jobRepository.findByCompanyIdAndStatus(companyId, status, pageable);

        return PageResponse.from(jobs.map(JobSummaryResponse::from));
    }

    @Transactional
    public JobResponse publish(Long userId, Long jobId) {
        JobEntity job = findMineOrThrow(userId, jobId);
        if (job.getStatus() != JobStatus.DRAFT) {
            throw new ConflictException("Only a draft can be published");
        }
        if (!job.getCompany().isVerified()) {
            throw new ConflictException("Your company must be verified by an admin before publishing jobs");
        }
        if (job.getClosesAt() != null && job.getClosesAt().isBefore(Instant.now())) {
            throw new ConflictException("The application deadline has already passed");
        }
        job.setStatus(JobStatus.PUBLISHED);
        job.setPublishedAt(Instant.now());
        return JobResponse.from(job, jobSkillRepository.findByJobIdOrderBySkillNameAsc(job.getId()));
    }

    @Transactional
    public JobResponse close(Long userId, Long jobId) {
        JobEntity job = findMineOrThrow(userId, jobId);
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new ConflictException("Only a published job can be closed");
        }
        job.setStatus(JobStatus.CLOSED);      // publishedAt stays: it records when it went live
        return JobResponse.from(job, jobSkillRepository.findByJobIdOrderBySkillNameAsc(job.getId()));
    }



    @Transactional
    public JobResponse create(Long userId, JobRequest request) {
        CompanyMemberEntity member = companyAccess.membershipOf(userId);

        JobEntity job = new JobEntity();
        job.setCompany(member.getCompany());
        job.setCreatedBy(userRepository.getReferenceById(userId));
        apply(job,request);
        jobRepository.save(job);
        List<JobSkillEntity> skills = replaceSkills(job,request.skills());

        return JobResponse.from(job,skills);

    }
    @Transactional
    public JobResponse update(Long userId, Long jobId, JobRequest request) {
        JobEntity job = findMineOrThrow(userId, jobId);
        if (job.getStatus() == JobStatus.CLOSED || job.getStatus() == JobStatus.ARCHIVED) {
            throw new ConflictException("A closed job can't be edited");
        }
        apply(job, request);                                         // dirty checking, no save()
        List<JobSkillEntity> skills = replaceSkills(job, request.skills());
        return JobResponse.from(job, skills);
    }

    private void apply(JobEntity job, JobRequest request) {
        job.setTitle(request.title().trim());
        job.setDescription(request.description().trim());
        job.setCategory(findCategory(request.categoryId()));
        job.setLocation(trimOrNull(request.location()));
        job.setWorkMode(request.workMode());
        job.setContractType(request.contractType());
        job.setExperienceLevel(request.experienceLevel());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        if (request.currency() != null) {
            job.setCurrency(request.currency());  // null → keep the current value ("TND" for a new job)
        }
        job.setClosesAt(request.closesAt());
        job.setAssessment(request.assessmentId() == null ? null
                : assessmentService.usableOrThrow(job.getCompany().getId(), request.assessmentId()));
    }
    private JobCategoryEntity findCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return jobCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new BadRequestException("Unknown category"));
    }

    private List<JobSkillEntity> replaceSkills(JobEntity job, List<JobSkillItem> items){
        Map<String,Boolean> wanted = new LinkedHashMap<>();
        for (JobSkillItem item : items) {
            wanted.merge(SkillService.normalize(item.name()), item.required(), Boolean::logicalOr);
        }
        jobSkillRepository.deleteAllOfJob(job.getId());

        List<JobSkillEntity> links = new ArrayList<>();
        for (Map.Entry<String,Boolean> entry : wanted.entrySet()) {
            JobSkillEntity link = new JobSkillEntity();
            link.setJob(job);                                      // @MapsId("jobId")
            link.setSkill(skillService.findOrCreate(entry.getKey())); // @MapsId("skillId")
            link.setRequired(entry.getValue());
            links.add(link);
        }
        return jobSkillRepository.saveAll(links);
    }
    private static String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
    private JobEntity findMineOrThrow(Long userId, Long jobId) {
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        return jobRepository.findByIdAndCompanyId(jobId, companyId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
    }

}
