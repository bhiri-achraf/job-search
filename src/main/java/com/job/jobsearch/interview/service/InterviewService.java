package com.job.jobsearch.interview.service;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.repository.ApplicationRepository;
import com.job.jobsearch.application.service.ApplicationStatusService;
import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.common.exception.ConflictException;
import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.repository.CompanyMemberRepository;
import com.job.jobsearch.company.service.CompanyAccess;
import com.job.jobsearch.interview.dto.CompleteInterviewRequest;
import com.job.jobsearch.interview.dto.InterviewRequest;
import com.job.jobsearch.interview.dto.InterviewResponse;
import com.job.jobsearch.interview.entity.InterviewEntity;
import com.job.jobsearch.interview.entity.InterviewMode;
import com.job.jobsearch.interview.entity.InterviewStatus;
import com.job.jobsearch.interview.repository.InterviewRepository;
import com.job.jobsearch.notification.entity.NotificationType;
import com.job.jobsearch.notification.service.NotificationService;
import com.job.jobsearch.user.entity.UserRole;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

// GUIDE stage 8
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class InterviewService {

    private static final Set<ApplicationStatus> CAN_SCHEDULE =
            Set.of(ApplicationStatus.SHORTLISTED, ApplicationStatus.ASSESSMENT, ApplicationStatus.INTERVIEW);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM, HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final CompanyAccess companyAccess;
    private final UserRepository userRepository;
    private final ApplicationStatusService statusService;
    private final NotificationService notificationService;

    // POST /api/applications/{id}/interviews
    @Transactional
    public InterviewResponse schedule(Long userId, Long applicationId, InterviewRequest request) {
        CompanyMemberEntity me = companyAccess.membershipOf(userId);
        Long companyId = me.getCompany().getId();
        ApplicationEntity application = applicationRepository.findWithJobById(applicationId)
                .filter(a -> a.getJob().getCompany().getId().equals(companyId))
                .orElseThrow(() -> new NotFoundException("Application not found"));
        if (!CAN_SCHEDULE.contains(application.getStatus())) {
            throw new ConflictException("An interview can't be scheduled for an application that is "
                    + application.getStatus().name().toLowerCase());
        }
        checkMode(request);

        // the interviewer: me, or a colleague of the SAME company
        Long interviewerId = request.interviewerId() == null ? userId : request.interviewerId();
        CompanyMemberEntity interviewer = companyMemberRepository.findById(interviewerId)
                .filter(m -> m.getCompany().getId().equals(companyId))
                .orElseThrow(() -> new BadRequestException("The interviewer must be a member of your company"));

        int duration = request.durationMinutes() == null ? 45 : request.durationMinutes();
        Instant start = request.scheduledAt().truncatedTo(ChronoUnit.MINUTES);
        if (interviewRepository.interviewerBusy(interviewer.getUserId(), start, start.plus(duration, ChronoUnit.MINUTES))) {
            throw new ConflictException(interviewer.getUser().getEmail() + " already has an interview at that time");
        }

        InterviewEntity interview = new InterviewEntity();
        interview.setApplication(application);
        interview.setScheduledBy(userRepository.getReferenceById(userId));
        interview.setInterviewer(interviewer.getUser());
        interview.setScheduledAt(start);
        interview.setDurationMinutes(duration);
        interview.setMode(request.mode());
        interview.setProvider(request.mode() == InterviewMode.VIDEO ? request.provider() : null);
        interview.setMeetingUrl(request.mode() == InterviewMode.VIDEO ? request.meetingUrl().trim() : null);
        interview.setLocation(request.mode() == InterviewMode.ONSITE ? request.location().trim() : trimOrNull(request.location()));
        interviewRepository.save(interview);

        // SHORTLISTED / ASSESSMENT -> INTERVIEW (history + its own notification)
        if (application.getStatus() != ApplicationStatus.INTERVIEW) {
            statusService.move(application, ApplicationStatus.INTERVIEW, userId, null);
        }
        notificationService.notify(application.getCandidate().getUserId(), NotificationType.INTERVIEW_SCHEDULED,
                "Interview for " + application.getJob().getTitle() + " on " + WHEN.format(start),
                "/candidate/applications/" + application.getId());
        return InterviewResponse.forRecruiter(interview);
    }

    // GET /api/me/interviews: one endpoint, both roles
    public List<InterviewResponse> findMine(Long userId, UserRole role) {
        if (role == UserRole.CANDIDATE) {
            return interviewRepository.findByApplicationCandidateUserIdOrderByScheduledAtAsc(userId).stream()
                    .map(InterviewResponse::forCandidate).toList();
        }
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        return interviewRepository.findByApplicationJobCompanyIdOrderByScheduledAtAsc(companyId).stream()
                .map(InterviewResponse::forRecruiter).toList();
    }

    @Transactional
    public InterviewResponse cancel(Long userId, Long id) {
        InterviewEntity interview = scheduledOrThrow(userId, id);
        interview.setStatus(InterviewStatus.CANCELLED);
        ApplicationEntity application = interview.getApplication();
        notificationService.notify(application.getCandidate().getUserId(), NotificationType.INTERVIEW_CANCELLED,
                "Interview for " + application.getJob().getTitle() + " on " + WHEN.format(interview.getScheduledAt()) + " was cancelled",
                "/candidate/applications/" + application.getId());
        return InterviewResponse.forRecruiter(interview);
    }

    @Transactional
    public InterviewResponse complete(Long userId, Long id, CompleteInterviewRequest request) {
        InterviewEntity interview = scheduledOrThrow(userId, id);
        interview.setStatus(InterviewStatus.COMPLETED);
        interview.setFeedback(trimOrNull(request.feedback()));
        interview.setRating(request.rating());              // only allowed on COMPLETED (chk_interview_rating)
        return InterviewResponse.forRecruiter(interview);
    }

    @Transactional
    public InterviewResponse noShow(Long userId, Long id) {
        InterviewEntity interview = scheduledOrThrow(userId, id);
        interview.setStatus(InterviewStatus.NO_SHOW);
        return InterviewResponse.forRecruiter(interview);
    }

    private InterviewEntity scheduledOrThrow(Long userId, Long id) {
        Long companyId = companyAccess.membershipOf(userId).getCompany().getId();
        InterviewEntity interview = interviewRepository.findByIdAndApplicationJobCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Interview not found"));
        if (interview.getStatus() != InterviewStatus.SCHEDULED) {
            throw new ConflictException("This interview is already " + interview.getStatus().name().toLowerCase().replace('_', ' '));
        }
        return interview;
    }

    // the same rules as chk_interview_mode, with a readable 400 instead of a 409 from the database
    private static void checkMode(InterviewRequest r) {
        if (r.mode() == InterviewMode.VIDEO && (r.provider() == null || r.meetingUrl() == null || r.meetingUrl().isBlank())) {
            throw new BadRequestException("A video interview needs a provider and a meeting link");
        }
        if (r.mode() == InterviewMode.ONSITE && (r.location() == null || r.location().isBlank())) {
            throw new BadRequestException("An onsite interview needs an address");
        }
    }

    private static String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
