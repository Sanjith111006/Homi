package com.homi.notifications.application;

import com.homi.common.security.HouseholdContext;
import com.homi.notifications.domain.PushSubscription;
import com.homi.notifications.persistence.PushSubscriptionRepository;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Browser push registration (US-73, API.md §8.12). Tokens are never logged or returned. */
@Service
public class PushSubscriptionService {

    private final PushSubscriptionRepository subscriptions;
    private final Clock clock;

    PushSubscriptionService(PushSubscriptionRepository subscriptions, Clock clock) {
        this.subscriptions = subscriptions;
        this.clock = clock;
    }

    /**
     * Registers this browser. A token already registered to another user moves to the current
     * user (shared device).
     */
    @Transactional
    public Registration register(HouseholdContext context, String fcmToken, String userAgent) {
        Optional<PushSubscription> existing = subscriptions.findByFcmToken(fcmToken);
        if (existing.isPresent()) {
            existing.get().moveTo(context.userId(), userAgent, clock.instant());
            return new Registration(existing.get().getId(), false);
        }
        PushSubscription created = subscriptions.save(
                new PushSubscription(context.userId(), fcmToken, userAgent, clock.instant()));
        return new Registration(created.getId(), true);
    }

    /** Stops push on this browser; a token that is unknown or belongs to someone else is ignored. */
    @Transactional
    public void unregister(HouseholdContext context, String fcmToken) {
        subscriptions.findByFcmToken(fcmToken)
                .filter(subscription -> subscription.getUserId().equals(context.userId()))
                .ifPresent(subscriptions::delete);
    }

    public record Registration(UUID id, boolean created) {
    }
}
