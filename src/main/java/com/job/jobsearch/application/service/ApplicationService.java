package com.job.jobsearch.application.service;

import com.job.jobsearch.application.dto.ApplicationResponse;
import com.job.jobsearch.application.dto.ApplyRequest;
import com.job.jobsearch.application.dto.ChangeStatusRequest;
import com.job.jobsearch.application.dto.EmployerApplicationResponse;
import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.entity.ApplicationStatusHistoryEntity;
import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.application.repository.ApplicationStatusHistoryRepository;
import com.job.jobsearch.candidate.entity.CvDocumentEntity;
import com.job.jobsearch.candidate.repository.CandidateProfileRepository;
import com.job.jobsearch.candidate.repository.CvDocumentRepository;
import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.ConflictException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.common.web.Paging;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.job.entity.JobEntity;
import com.job.jobsearch.job.repository.JobRepository;
import com.job.jobsearch.job.repository.JobSpecs;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ApplicationService {
    // what the front may send in ?sort=  →  the entity field
    private static final Map<String, String> EMPLOYER_SORTABLE = Map.of(
            "createdAt", "createdAt",
            "aiScore", "aiScore"
    );

    private final CompanyAccess companyAccess;
    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository applicationStatusHistoryRepository;
    private final JobRepository jobRepository;
    private final CvDocumentRepository cvDocumentRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final UserRepository userRepository;

    // GET /api/me/jobs/{jobId}/applications?status=SUBMITTED&sort=aiScore,desc&page=0&size=20
    public PageResponse<EmployerApplicationResponse> findForJob(Long userId, Long jobId, ApplicationStatus status,
                                                                int page, int size, String sort) {
        // 1. the job must belong to MY company: another company's job gives 404, same as one that doesn't exist
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        if (!jobRepository.existsByIdAndCompanyId(jobId, companyId)) {
            throw new NotFoundException("Job not found");
        }

        // 2. sort only on whitelisted fields; by default the newest come first
        Pageable pageable = Paging.of(page, size, sort, EMPLOYER_SORTABLE,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        // 3. one query or the other, both with the @EntityGraph
        Page<ApplicationEntity> applications = (status == null)
                ? applicationRepository.findByJobId(jobId, pageable)
                : applicationRepository.findByJobIdAndStatus(jobId, status, pageable);

        return PageResponse.from(applications.map(EmployerApplicationResponse::from));
    }
    @Transactional
    public ApplicationResponse apply(Long userId, Long jobId, ApplyRequest request){
        // 1. the job must be open to the public right now (published, verified company, deadline not passed)
        JobEntity job = jobRepository.findOne(JobSpecs.isPublic().and(JobSpecs.idIs(jobId)))
                .orElseThrow(() -> new NotFoundException("Job not found"));

        // 2. once per job per candidate
        if (applicationRepository.existsByJobIdAndCandidateUserId(jobId, userId)) {
            throw new ConflictException("You already applied to this job");
        }

        // 3. which CV: the one chosen (must be MINE), or my default
        CvDocumentEntity cv = chooseCv(userId, request.cvId());

        // 4. the application: points to the CV's FILE, not to the cv_document
        ApplicationEntity application = new ApplicationEntity();
        application.setJob(job);
        application.setCandidate(candidateProfileRepository.getReferenceById(userId));
        application.setCvFile(cv.getFile());
        application.setCoverLetter(trimOrNull(request.coverLetter()));
        applicationRepository.save(application);           // status SUBMITTED, aiStatus PENDING (defaults)

        // 5. first line of its history: null → SUBMITTED
        recordStatus(application, null, ApplicationStatus.SUBMITTED, userId, null);

        return ApplicationResponse.from(application);

    }
    // GET /api/me/applications?status=INTERVIEW&page=0&size=20
    public PageResponse<ApplicationResponse> findMine(Long userId, ApplicationStatus status, int page, int size) {
        Pageable pageable = Paging.of(page, size, null, Map.of(), Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<ApplicationEntity> applications = (status == null)
                ? applicationRepository.findByCandidateUserId(userId, pageable)
                : applicationRepository.findByCandidateUserIdAndStatus(userId, status, pageable);

        return PageResponse.from(applications.map(ApplicationResponse::from));
    }

    // POST /api/me/applications/{id}/withdraw
    @Transactional
    public ApplicationResponse withdraw(Long userId, Long applicationId) {
        ApplicationEntity application = findMineOrThrow(userId, applicationId);

        ApplicationStatus from = application.getStatus();
        if (from.isFinal()) {
            throw new ConflictException("This application is already " + from.name().toLowerCase());
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);         // dirty checking, no save()
        recordStatus(application, from, ApplicationStatus.WITHDRAWN, userId, null);
        return ApplicationResponse.from(application);
    }

    private ApplicationEntity findMineOrThrow(Long userId, Long applicationId) {
        return applicationRepository.findByIdAndCandidateUserId(applicationId, userId)
                .orElseThrow(() -> new NotFoundException("Application not found"));
    }
    private CvDocumentEntity chooseCv(Long userId, Long cvId) {
        if (cvId != null) {
            return cvDocumentRepository.findByIdAndCandidateUserId(cvId, userId)
                    .orElseThrow(() -> new NotFoundException("CV not found"));
        }
        return cvDocumentRepository.findByCandidateUserIdAndDefaultCvTrue(userId)
                .orElseThrow(() -> new ConflictException("Upload a CV before applying"));
    }
    // POST /api/me/applications/{id}/status   {status, note}
    @Transactional
    public EmployerApplicationResponse changeStatus(Long userId, Long applicationId, ChangeStatusRequest request) {
        // 1. only applications to MY company's jobs: any other one gives 404
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        ApplicationEntity application = applicationRepository.findByIdAndJobCompanyId(applicationId, companyId)
                .orElseThrow(() -> new NotFoundException("Application not found"));

        ApplicationStatus from = application.getStatus();
        ApplicationStatus to = request.status();

        // 2. statuses a recruiter can never SET: SUBMITTED is where it starts, WITHDRAWN belongs to the candidate
        if (to == ApplicationStatus.SUBMITTED || to == ApplicationStatus.WITHDRAWN) {
            throw new BadRequestException("A recruiter cannot set the status " + to);
        }

        // 3. the state machine: the table lives in the enum
        if (!from.canMoveTo(to)) {
            throw new ConflictException("Cannot move an application from " + from + " to " + to);
        }

        // 4. ASSESSMENT needs a test on the job: assessments don't exist yet (stage 7)
        if (to == ApplicationStatus.ASSESSMENT) {
            throw new ConflictException("This job has no assessment");
        }

        // 5. change + history, same transaction: both are saved, or neither
        application.setStatus(to);                                        // dirty checking, no save()
        recordStatus(application, from, to, userId, trimOrNull(request.note()));

        return EmployerApplicationResponse.from(application);
    }

    // every status change goes through here, so the history is never forgotten
    private void recordStatus(ApplicationEntity application, ApplicationStatus from, ApplicationStatus to,
                              Long changedBy, String note) {
        ApplicationStatusHistoryEntity row = new ApplicationStatusHistoryEntity();
        row.setApplication(application);
        row.setFromStatus(from);
        row.setToStatus(to);
        row.setChangedBy(userRepository.getReferenceById(changedBy));
        row.setNote(note);
        applicationStatusHistoryRepository.save(row);
    }

    private static String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
