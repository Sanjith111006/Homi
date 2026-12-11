package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionResult;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.domain.RuleId;
import com.homi.wardrobe.domain.events.OutfitSelected;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * R10 (PRD §9.8.2, J7 step 5, US-65, P2): after "Wear today", offer an "Iron outfit" task for this
 * evening. Accepting creates an ordinary task through {@code POST /tasks} (API.md §7.2).
 */
@Component
class R10IronOutfitRule {

    static final String TYPE = "IRON_OUTFIT";
    /** "The evening before": the task is due at 8 PM; later than that it is just due today. */
    static final LocalTime EVENING = LocalTime.of(20, 0);
    private static final int REMINDER_OFFSET_MINUTES = 15;

    private final RuleRunner runner;
    private final HouseholdTime householdTime;
    private final ActionBatchRecorder recorder;

    R10IronOutfitRule(RuleRunner runner, HouseholdTime householdTime, ActionBatchRecorder recorder) {
        this.runner = runner;
        this.householdTime = householdTime;
        this.recorder = recorder;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(OutfitSelected event) {
        runner.runAfterCommit(RuleId.R10, event, event.householdId(), null, () -> {
            recorder.suggest(suggestion(householdTime.now(event.householdId())));
            return Outcome.applied("outfit " + event.outfitId());
        });
    }

    private static ActionResult.Suggestion suggestion(LocalDateTime now) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", "Iron outfit");
        body.put("dueDate", now.toLocalDate().toString());
        if (now.toLocalTime().isBefore(EVENING)) {
            body.put("dueTime", EVENING.toString());
            body.put("reminderOffsetMinutes", REMINDER_OFFSET_MINUTES);
        }
        body.put("priority", "LOW");
        return new ActionResult.Suggestion(TYPE, "Add a task to iron your outfit this evening?",
                Map.of("method", "POST", "path", "/tasks", "body", body));
    }
}
