package com.job.jobsearch.application.service;

import com.job.jobsearch.application.dto.*;
import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.repository.ApplicationNoteRepository;
import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.application.repository.ApplicationStatusHistoryRepository;
import com.job.jobsearch.assessment.service.AttemptService;
import com.job.jobsearch.candidate.service.CandidateViewService;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.interview.dto.InterviewResponse;
import com.job.jobsearch.interview.repository.InterviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// the two "one application" pages: the candidate's and the recruiter's
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ApplicationDetailService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final ApplicationNoteRepository noteRepository;
    private final InterviewRepository interviewRepository;
    private final AttemptService attemptService;
    private final CandidateViewService candidateViewService;
    private final CompanyAccess companyAccess;

    // GET /api/me/applications/{id}
    public ApplicationDetailResponse forCandidate(Long userId, Long applicationId) {
        ApplicationEntity a = applicationRepository.findWithJobById(applicationId)
                .filter(app -> app.getCandidate().getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Application not found"));
        return new ApplicationDetailResponse(ApplicationResponse.from(a), timeline(a),
                attemptService.summaryFor(a),
                interviewRepository.findByApplicationIdOrderByScheduledAtAsc(a.getId()).stream()
                        .map(InterviewResponse::forCandidate).toList());   // no recruiter feedback
    }

    // GET /api/applications/{id}
    public EmployerApplicationDetailResponse forRecruiter(Long userId, Long applicationId) {
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        ApplicationEntity a = applicationRepository.findWithJobById(applicationId)
                .filter(app -> app.getJob().getCompany().getId().equals(companyId))
                .orElseThrow(() -> new NotFoundException("Application not found"));
        return new EmployerApplicationDetailResponse(
                EmployerApplicationResponse.from(a),
                a.getJob().getId(),
                a.getJob().getTitle(),
                a.getJob().getAssessment() != null,
                a.getStatus().nextAllowed().stream()
                        .filter(s -> s != com.job.jobsearch.application.entity.ApplicationStatus.WITHDRAWN)
                        .sorted().toList(),
                a.getAiBreakdown(),
                candidateViewService.view(a.getCandidate().getUserId()),
                timeline(a),
                noteRepository.findByApplicationIdOrderByIdAsc(a.getId()).stream().map(NoteResponse::from).toList(),
                attemptService.summaryFor(a),
                interviewRepository.findByApplicationIdOrderByScheduledAtAsc(a.getId()).stream()
                        .map(InterviewResponse::forRecruiter).toList());
    }

    private List<TimelineItem> timeline(ApplicationEntity a) {
        return historyRepository.findByApplicationIdOrderByIdAsc(a.getId()).stream().map(TimelineItem::from).toList();
    }
}
