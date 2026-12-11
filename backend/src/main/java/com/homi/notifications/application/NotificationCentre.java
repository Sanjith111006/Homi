package com.homi.notifications.application;

import com.homi.common.error.NotFoundException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.PageResponse;
import com.homi.notifications.domain.Notification;
import com.homi.notifications.persistence.NotificationRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The in-app notification centre (S30, US-72, API.md §8.12). Users only ever see their own. */
@Service
public class NotificationCentre {

    private final NotificationRepository notifications;
    private final Clock clock;

    NotificationCentre(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationView> list(HouseholdContext context, boolean unreadOnly, int page, int size) {
        PageRequest request = PageRequest.of(page, size);
        Page<Notification> found = unreadOnly
                ? notifications.findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(context.userId(), request)
                : notifications.findByUserIdOrderByCreatedAtDesc(context.userId(), request);
        return PageResponse.of(found, NotificationCentre::view);
    }

    @Transactional(readOnly = true)
    public long unreadCount(HouseholdContext context) {
        return notifications.countByUserIdAndReadAtIsNull(context.userId());
    }

    @Transactional
    public void markRead(HouseholdContext context, UUID notificationId) {
        notifications.findByIdAndUserId(notificationId, context.userId())
                .orElseThrow(NotFoundException::new)
                .markRead(clock.instant());
    }

    @Transactional
    public void markAllRead(HouseholdContext context) {
        notifications.markAllRead(context.userId(), clock.instant());
    }

    private static NotificationView view(Notification notification) {
        return new NotificationView(notification.getId(), notification.getType(), notification.getTitle(),
                notification.getBody(), notification.getLinkPath(), notification.isRead(),
                notification.getCreatedAt());
    }
}
