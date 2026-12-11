package com.homi.intelligence.rules;

import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.domain.RuleId;
import com.homi.notifications.application.NewNotification;
import com.homi.notifications.application.NotificationService;
import com.homi.notifications.application.NotificationType;
import com.homi.pantry.application.PantryItemExpiringSoon;
import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.application.PantryQueryService.ExpiringBatch;
import com.homi.recipes.application.RecipeQueryService;
import com.homi.recipes.application.RecipeViews.RecipeCard;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * R6 (PRD §9.8.2): when the daily check finds food expiring within 2 days, every member is told,
 * with the best recipe that uses it. One notification per batch and member: the dedupe key makes
 * a repeated daily run send nothing twice (FR-NOT-06).
 */
@Component
class R6ExpiringItemRule {

    /** PRD §9.8.1: "expiring soon" means within 2 days. */
    static final int EXPIRING_SOON_DAYS = 2;

    private final RuleRunner runner;
    private final HouseholdDirectory directory;
    private final HouseholdTime householdTime;
    private final PantryQueryService pantry;
    private final RecipeQueryService recipes;
    private final NotificationService notifications;

    R6ExpiringItemRule(RuleRunner runner, HouseholdDirectory directory, HouseholdTime householdTime,
                       PantryQueryService pantry, RecipeQueryService recipes, NotificationService notifications) {
        this.runner = runner;
        this.directory = directory;
        this.householdTime = householdTime;
        this.pantry = pantry;
        this.recipes = recipes;
        this.notifications = notifications;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    void on(PantryItemExpiringSoon event) {
        runner.runAfterCommit(RuleId.R6, event, event.householdId(), null, () -> apply(event));
    }

    private Outcome apply(PantryItemExpiringSoon event) {
        LocalDate today = householdTime.today(event.householdId());
        Optional<ExpiringBatch> batch = pantry.expiringWithin(event.householdId(), EXPIRING_SOON_DAYS, today).stream()
                .filter(candidate -> candidate.batchId().equals(event.batchId()))
                .findFirst();
        if (batch.isEmpty()) {
            // Used up or discarded since the daily check ran: nothing to warn about
            return Outcome.duplicate("batch " + event.batchId() + " no longer expiring");
        }
        String name = pantry.ingredient(event.householdId(), batch.get().ingredientId())
                .map(PantryQueryService.IngredientRef::name)
                .orElse("Some food");
        String title = name + " expires " + when(event.expiryDate(), today);
        String body = recipes.recipesUsing(event.householdId(), batch.get().ingredientId(), today).stream()
                .findFirst()
                .map(RecipeCard::name)
                .map(recipe -> "Use it in " + recipe + ".")
                .orElse("Use it soon or update your Pantry.");
        int sent = 0;
        for (HouseholdDirectory.MemberInfo member : directory.listMembers(event.householdId())) {
            String dedupeKey = "EXPIRY_ALERT:" + event.batchId() + ":" + member.userId();
            if (notifications.notify(new NewNotification(event.householdId(), member.userId(),
                    NotificationType.EXPIRY_ALERT, title, body, LinkedChangeWriter.PANTRY_PATH, dedupeKey))
                    .isPresent()) {
                sent++;
            }
        }
        String details = "batch " + event.batchId() + ": " + sent + " notified";
        return sent == 0 ? Outcome.duplicate(details) : Outcome.applied(details);
    }

    private static String when(LocalDate expiryDate, LocalDate today) {
        if (!expiryDate.isAfter(today)) {
            return "today";
        }
        long days = expiryDate.toEpochDay() - today.toEpochDay();
        return days == 1 ? "tomorrow" : "in " + days + " days";
    }
}
