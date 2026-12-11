package com.homi.notifications.application;

import com.homi.accounts.application.UserDirectory;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.domain.events.MemberJoined;
import com.homi.household.domain.events.MemberRemoved;
import com.homi.notifications.persistence.NotificationRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** {@code HOUSEHOLD} notifications (FR-NOT-01) and cleanup when a member leaves (DATABASE.md §5.1). */
@Component
class NotificationHouseholdListener {

    private final NotificationService notifications;
    private final NotificationRepository repository;
    private final HouseholdDirectory directory;
    private final UserDirectory users;
    private final Clock clock;

    NotificationHouseholdListener(NotificationService notifications, NotificationRepository repository,
                                  HouseholdDirectory directory, UserDirectory users, Clock clock) {
        this.notifications = notifications;
        this.repository = repository;
        this.directory = directory;
        this.users = users;
        this.clock = clock;
    }

    /** API.md §8.3: existing members are told when someone joins, after the join commits. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onMemberJoined(MemberJoined event) {
        String name = users.findNames(List.of(event.userId())).getOrDefault(event.userId(), "Someone");
        long joinedAt = clock.instant().getEpochSecond();
        directory.listMembers(event.householdId()).stream()
                .filter(member -> !member.userId().equals(event.userId()))
                .forEach(member -> notifications.notify(new NewNotification(event.householdId(), member.userId(),
                        NotificationType.HOUSEHOLD, name + " joined the household", null, "/household",
                        "HOUSEHOLD:joined:" + event.householdId() + ":" + event.userId() + ":" + joinedAt + ":"
                                + member.userId())));
    }

    /** A member who leaves or is removed loses their notifications from that household. */
    @EventListener
    void onMemberRemoved(MemberRemoved event) {
        repository.deleteByHouseholdIdAndUserId(event.householdId(), event.userId());
    }
}
