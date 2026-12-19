package com.job.jobsearch.notification.controller;

import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.common.web.PageResponse;
import com.job.jobsearch.notification.dto.NotificationResponse;
import com.job.jobsearch.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// any logged-in user: candidates and recruiters both get notifications
@RestController
@RequestMapping("/api/me/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public PageResponse<NotificationResponse> findMine(@CurrentUserId Long userId,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return notificationService.findMine(userId, page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@CurrentUserId Long userId) {
        return Map.of("count", notificationService.unreadCount(userId));
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@CurrentUserId Long userId, @PathVariable Long id) {
        return notificationService.markRead(userId, id);
    }

    @PostMapping("/read-all")
    public Map<String, Integer> markAllRead(@CurrentUserId Long userId) {
        return Map.of("updated", notificationService.markAllRead(userId));
    }
}
