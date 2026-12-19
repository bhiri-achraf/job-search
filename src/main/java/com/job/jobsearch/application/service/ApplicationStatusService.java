package com.job.jobsearch.application.service;

import com.job.jobsearch.application.entity.ApplicationEntity;
import com.job.jobsearch.application.entity.ApplicationStatus;
import com.job.jobsearch.application.entity.ApplicationStatusHistoryEntity;
import com.job.jobsearch.application.repository.ApplicationStatusHistoryRepository;
import com.job.jobsearch.notification.entity.NotificationType;
import com.job.jobsearch.notification.service.NotificationService;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

// GUIDE A3 rule 4: EVERY status change writes a history row and tells the candidate.
// ApplicationService and InterviewService both move applications: the rule lives here, once.
// The caller checks that the move is allowed (canMoveTo) and runs inside its transaction.
@Service
@RequiredArgsConstructor
public class ApplicationStatusService {

    private final ApplicationStatusHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    // a recruiter moved it: status + history + notification to the candidate
    @Transactional
    public void move(ApplicationEntity application, ApplicationStatus to, Long changedBy, String note) {
        ApplicationStatus from = application.getStatus();
        application.setStatus(to);                                    // dirty checking, no save()
        record(application, from, to, changedBy, note);

        String job = application.getJob().getTitle();
        String link = "/candidate/applications/" + application.getId();
        Long candidateId = application.getCandidate().getUserId();
        if (to == ApplicationStatus.ASSESSMENT) {
            notificationService.notify(candidateId, NotificationType.ASSESSMENT_ASSIGNED,
                    "You have a test to take for " + job, link);
        } else {
            notificationService.notify(candidateId, NotificationType.APPLICATION_STATUS_CHANGED,
                    "Your application for " + job + " is now " + to.name().toLowerCase(Locale.ROOT), link);
        }
    }

    // history only: the first row (null -> SUBMITTED) and the candidate's own withdraw
    @Transactional
    public void record(ApplicationEntity application, ApplicationStatus from, ApplicationStatus to,
                       Long changedBy, String note) {
        ApplicationStatusHistoryEntity row = new ApplicationStatusHistoryEntity();
        row.setApplication(application);
        row.setFromStatus(from);
        row.setToStatus(to);
        row.setChangedBy(userRepository.getReferenceById(changedBy));
        row.setNote(note);
        historyRepository.save(row);
    }
}
