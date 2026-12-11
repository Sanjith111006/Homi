package com.homi.notifications.application;

import com.homi.accounts.application.NotificationPreferences;
import com.homi.notifications.domain.Notification;
import com.homi.notifications.domain.PushSubscription;
import com.homi.notifications.persistence.NotificationRepository;
import com.homi.notifications.persistence.PushSubscriptionRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends the push for a new notification after its transaction commits (ARCHITECTURE.md §6.4,
 * API.md §10.2): only if the user has the type enabled (US-74) and registered browsers. Failures
 * are logged; the in-app notification stays either way (INT-01). Invalid tokens are deleted.
 */
@Component
class PushDispatcher {

    private static final Logger log = LoggerFactory.getLogger(PushDispatcher.class);

    private final NotificationRepository notifications;
    private final PushSubscriptionRepository subscriptions;
    private final NotificationPreferences preferences;
    private final PushSender pushSender;
    private final TransactionTemplate transactions;
    private final Clock clock;

    PushDispatcher(NotificationRepository notifications, PushSubscriptionRepository subscriptions,
                   NotificationPreferences preferences, PushSender pushSender,
                   PlatformTransactionManager transactionManager, Clock clock) {
        this.notifications = notifications;
        this.subscriptions = subscriptions;
        this.preferences = preferences;
        this.pushSender = pushSender;
        // After commit the old transaction is still bound, so work here needs its own transaction
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    void onNotificationCreated(NotificationCreated event) {
        try {
            dispatch(event.notificationId());
        } catch (RuntimeException failure) {
            log.warn("Push for notification {} failed", event.notificationId(), failure);
        }
    }

    private void dispatch(UUID notificationId) {
        Delivery delivery = transactions.execute(status -> prepare(notificationId));
        if (delivery == null || delivery.tokens().isEmpty()) {
            return;
        }
        List<String> invalid = new ArrayList<>();
        boolean anySent = false;
        for (String token : delivery.tokens()) {
            PushSender.Result result = pushSender.send(token, delivery.message());
            anySent |= result == PushSender.Result.SENT;
            if (result == PushSender.Result.INVALID_TOKEN) {
                invalid.add(token);
            } else if (result == PushSender.Result.FAILED) {
                log.warn("Push delivery failed for notification {}", notificationId);
            }
        }
        boolean sent = anySent;
        transactions.executeWithoutResult(status -> record(notificationId, delivery.tokens(), invalid, sent));
    }

    private Delivery prepare(UUID notificationId) {
        Notification notification = notifications.findById(notificationId).orElse(null);
        if (notification == null
                || preferences.findDisabledTypes(notification.getUserId()).contains(notification.getType().name())) {
            return null;
        }
        List<String> tokens = subscriptions.findByUserId(notification.getUserId()).stream()
                .map(PushSubscription::getFcmToken)
                .toList();
        return new Delivery(tokens, new PushSender.PushMessage(notification.getId().toString(),
                notification.getType().name(), notification.getTitle(), notification.getBody(),
                notification.getLinkPath()));
    }

    private void record(UUID notificationId, List<String> tokens, List<String> invalid, boolean sent) {
        tokens.forEach(token -> subscriptions.findByFcmToken(token).ifPresent(subscription -> {
            if (invalid.contains(token)) {
                subscriptions.delete(subscription);
            } else {
                subscription.markUsed(clock.instant());
            }
        }));
        if (sent) {
            notifications.findById(notificationId).ifPresent(notification -> notification.markPushSent(clock.instant()));
        }
    }

    private record Delivery(List<String> tokens, PushSender.PushMessage message) {
    }
}
