package com.homi.intelligence.rules;

import com.homi.common.security.HouseholdRole;
import com.homi.homecare.domain.events.ChoreMissed;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdDirectory.MemberInfo;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.domain.RuleId;
import com.homi.notifications.application.NewNotification;
import com.homi.notifications.application.NotificationService;
import com.homi.notifications.application.NotificationType;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * R11 (PRD §9.8.2, J5): a missed chore is reported to its assignee and to the Owner, who can
 * reschedule it from HomeCare. One notification per occurrence and recipient (FR-NOT-06).
 */
@Component
class R11ChoreMissedRule {

    static final String HOMECARE_PATH = "/homecare";

    private final RuleRunner runner;
    private final HouseholdDirectory directory;
    private final NotificationService notifications;

    R11ChoreMissedRule(RuleRunner runner, HouseholdDirectory directory, NotificationService notifications) {
        this.runner = runner;
        this.directory = directory;
        this.notifications = notifications;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    void on(ChoreMissed event) {
        runner.runAfterCommit(RuleId.R11, event, event.householdId(), null, () -> apply(event));
    }

    private Outcome apply(ChoreMissed event) {
        Set<UUID> recipients = new LinkedHashSet<>();
        if (event.assigneeUserId() != null) {
            recipients.add(event.assigneeUserId());
        }
        directory.listMembers(event.householdId()).stream()
                .filter(member -> member.role() == HouseholdRole.OWNER)
                .map(MemberInfo::userId)
                .forEach(recipients::add);
        int sent = 0;
        for (UUID userId : recipients) {
            boolean isAssignee = userId.equals(event.assigneeUserId());
            String title = isAssignee ? "You missed a chore yesterday" : "A chore was missed yesterday";
            String dedupeKey = "CHORE_MISSED:" + event.occurrenceId() + ":" + userId;
            if (notifications.notify(new NewNotification(event.householdId(), userId, NotificationType.CHORE_MISSED,
                    title, "Open HomeCare to reschedule it.", HOMECARE_PATH, dedupeKey)).isPresent()) {
                sent++;
            }
        }
        String details = "occurrence " + event.occurrenceId() + ": " + sent + " notified";
        return sent == 0 ? Outcome.duplicate(details) : Outcome.applied(details);
    }
}
