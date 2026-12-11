package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionResult;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.domain.RuleId;
import com.homi.tasks.domain.events.TaskCompleted;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * R4 (PRD §9.8.2, ARCHITECTURE.md §6.3): finishing a cooking task asks "Update pantry?". The
 * client opens the confirmation sheet (S19) from the deduction preview; nothing changes until the
 * user confirms, which then triggers R5.
 */
@Component
class R4UpdatePantrySuggestionRule {

    static final String TYPE = "UPDATE_PANTRY";

    private final RuleRunner runner;
    private final ActionBatchRecorder recorder;

    R4UpdatePantrySuggestionRule(RuleRunner runner, ActionBatchRecorder recorder) {
        this.runner = runner;
        this.recorder = recorder;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(TaskCompleted event) {
        if (event.mealPlanId() == null || event.parentTaskId() != null) {
            return;
        }
        runner.runAfterCommit(RuleId.R4, event, event.householdId(), null, () -> {
            recorder.suggest(new ActionResult.Suggestion(TYPE, "Update pantry?", Map.of(
                    "method", "GET",
                    "path", "/meal-plans/" + event.mealPlanId() + "/deduction-preview")));
            return Outcome.applied("meal_plan " + event.mealPlanId());
        });
    }
}
