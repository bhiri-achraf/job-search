package com.job.jobsearch.notification.service;

import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.common.web.Paging;
import com.job.jobsearch.company.entity.CompanyMemberEntity;
import com.job.jobsearch.company.repository.CompanyMemberRepository;
import com.job.jobsearch.notification.dto.NotificationResponse;
import com.job.jobsearch.notification.entity.NotificationEntity;
import com.job.jobsearch.notification.entity.NotificationType;
import com.job.jobsearch.notification.repository.NotificationRepository;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

// Other services call notify(...) inside THEIR transaction: the status change and its
// notification are saved together, or neither (GUIDE A3.2)
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final UserRepository userRepository;

    @Transactional
    public void notify(Long userId, NotificationType type, String title, String link) {
        NotificationEntity n = new NotificationEntity();
        n.setUser(userRepository.getReferenceById(userId));
        n.setType(type);
        n.setTitle(title.length() > 200 ? title.substring(0, 197) + "..." : title);
        n.setLink(link);
        notificationRepository.save(n);
    }

    // every recruiter of the company (an application arrived, a test was submitted)
    @Transactional
    public void notifyCompany(Long companyId, NotificationType type, String title, String link) {
        for (CompanyMemberEntity member : companyMemberRepository.findByCompanyId(companyId)) {
            notify(member.getUserId(), type, title, link);
        }
    }

    public PageResponse<NotificationResponse> findMine(Long userId, int page, int size) {
        var pageable = Paging.of(page, size, null, Map.of(), Sort.unsorted());
        return PageResponse.from(notificationRepository.findByUserIdOrderByIdDesc(userId, pageable)
                .map(NotificationResponse::from));
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long id) {
        NotificationEntity n = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Notification not found"));
        if (n.getReadAt() == null) {
            n.setReadAt(Instant.now());
        }
        return NotificationResponse.from(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllRead(userId, Instant.now());
    }
}
