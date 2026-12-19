package com.job.jobsearch.notification.repository;

import com.job.jobsearch.notification.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

    // newest first: uses idx_notification_user (user_id, id DESC)
    Page<NotificationEntity> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    // the badge on the bell: uses the partial index idx_notification_unread
    long countByUserIdAndReadAtIsNull(Long userId);

    Optional<NotificationEntity> findByIdAndUserId(Long id, Long userId);

    // one UPDATE for all of them, not a loop
    @Modifying
    @Query("update NotificationEntity n set n.readAt = :now where n.user.id = :userId and n.readAt is null")
    int markAllRead(Long userId, Instant now);
}
