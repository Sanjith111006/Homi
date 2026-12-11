package com.homi.notifications.application;

import com.homi.notifications.domain.NotificationRules;
import com.homi.notifications.persistence.NotificationRepository;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implements {@link NotificationService}. */
@Service
class DefaultNotificationService implements NotificationService {

    private final NotificationRepository notifications;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    DefaultNotificationService(NotificationRepository notifications, ApplicationEventPublisher events, Clock clock) {
        this.notifications = notifications;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Optional<UUID> notify(NewNotification notification) {
        NotificationRules.problem(notification.title(), notification.linkPath()).ifPresent(problem -> {
            throw new IllegalArgumentException(problem);
        });
        UUID id = UUID.randomUUID();
        int inserted = notifications.insertIfNew(id, notification.householdId(), notification.userId(),
                notification.type().name(),
                NotificationRules.fit(notification.title(), NotificationRules.MAX_TITLE_LENGTH),
                NotificationRules.fit(notification.body(), NotificationRules.MAX_BODY_LENGTH),
                notification.linkPath(), notification.dedupeKey(), clock.instant());
        if (inserted == 0) {
            return Optional.empty();
        }
        events.publishEvent(new NotificationCreated(id));
        return Optional.of(id);
    }
}
