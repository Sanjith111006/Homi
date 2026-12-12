package com.homi.intelligence.application;

import com.homi.common.security.HouseholdContext;
import com.homi.household.application.HouseholdDirectory;
import com.homi.intelligence.application.BriefingService.Briefing;
import com.homi.notifications.application.NewNotification;
import com.homi.notifications.application.NotificationService;
import com.homi.notifications.application.NotificationType;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Morning briefing sender (ARCHITECTURE.md §4.5, FR-INT-04, J6): every 5 minutes, tells each
 * member whose own briefing time has arrived that the briefing is ready. The content itself is
 * computed when the dashboard asks for it. The dedupe key sends at most one per user per day,
 * however often the job runs (NFR-REL-01); one household failing does not stop the others.
 */
@Component
public class MorningBriefingJob {

    /** A briefing is "morning" news: a job that was down for longer does not send it late in the day. */
    static final Duration SEND_WINDOW = Duration.ofHours(2);
    private static final Logger log = LoggerFactory.getLogger(MorningBriefingJob.class);

    private final HouseholdDirectory directory;
    private final BriefingService briefings;
    private final NotificationService notifications;
    private final TransactionTemplate transactions;
    private final Clock clock;

    MorningBriefingJob(HouseholdDirectory directory, BriefingService briefings, NotificationService notifications,
                       TransactionTemplate transactions, Clock clock) {
        this.directory = directory;
        this.briefings = briefings;
        this.notifications = notifications;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT3M")
    public void run() {
        int sent = 0;
        for (Map.Entry<UUID, String> household : directory.listTimezones().entrySet()) {
            try {
                Integer count = transactions.execute(status -> sendFor(household.getKey(),
                        ZoneId.of(household.getValue())));
                sent += count == null ? 0 : count;
            } catch (RuntimeException failure) {
                log.error("Morning briefing failed for household {}", household.getKey(), failure);
            }
        }
        if (sent > 0) {
            log.info("Morning briefing: {} notifications", sent);
        }
    }

    private int sendFor(UUID householdId, ZoneId zone) {
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), zone);
        int sent = 0;
        for (HouseholdDirectory.MemberInfo member : directory.listMembers(householdId)) {
            // Each member has their own briefing time (PATCH /me), in household-local time.
            HouseholdContext context = HouseholdContext.member(member.userId(), householdId, member.role());
            LocalDateTime briefingAt = now.toLocalDate().atTime(briefings.briefingTime(context));
            if (now.isBefore(briefingAt) || !now.isBefore(briefingAt.plus(SEND_WINDOW))) {
                continue;
            }
            Briefing briefing = briefings.build(householdId, member.userId(), now);
            String dedupeKey = "MORNING_BRIEFING:" + member.userId() + ":" + now.toLocalDate();
            if (notifications.notify(new NewNotification(householdId, member.userId(),
                    NotificationType.MORNING_BRIEFING, "Your morning briefing is ready", body(briefing), "/home",
                    dedupeKey)).isPresent()) {
                sent++;
            }
        }
        return sent;
    }

    static String body(Briefing briefing) {
        int tasks = briefing.tasksToday().count();
        int chores = briefing.choresToday().count();
        return plural(tasks, "task") + " and " + plural(chores, "chore") + " today.";
    }

    private static String plural(int count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }
}
