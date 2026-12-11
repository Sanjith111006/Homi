package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionResult;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.domain.RuleId;
import com.homi.tasks.application.TaskQueryService;
import com.homi.tasks.application.TaskQueryService.NextStep;
import com.homi.tasks.domain.events.TaskCompleted;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * R7 (PRD §9.8.2, J4): after a step of a Laundry task, suggest a reminder for the next step in
 * 60 minutes. Other tasks get no suggestion (PRD R7). Accepting creates an ordinary task through
 * {@code POST /tasks}, so the user's normal permissions apply (API.md §7.2).
 */
@Component
class R7NextStepReminderRule {

    static final String TYPE = "NEXT_STEP_REMINDER";
    /** PRD R7 / J4: "Dry in 60 min". */
    static final int REMIND_AFTER_MINUTES = 60;
    private static final int TASK_REMINDER_OFFSET_MINUTES = 5;
    private static final int MAX_TITLE_LENGTH = 120;

    private final RuleRunner runner;
    private final TaskQueryService tasks;
    private final HouseholdTime householdTime;
    private final ActionBatchRecorder recorder;

    R7NextStepReminderRule(RuleRunner runner, TaskQueryService tasks, HouseholdTime householdTime,
                           ActionBatchRecorder recorder) {
        this.runner = runner;
        this.tasks = tasks;
        this.householdTime = householdTime;
        this.recorder = recorder;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(TaskCompleted event) {
        if (event.nextStepId() == null) {
            return;
        }
        Optional<NextStep> next = tasks.findNextUnlockedSteps(event.householdId(), event.userId()).stream()
                .filter(step -> step.stepId().equals(event.nextStepId()))
                .findFirst();
        if (next.isEmpty() || !isLaundry(next.get())) {
            return;
        }
        runner.runAfterCommit(RuleId.R7, event, event.householdId(), null, () -> {
            recorder.suggest(suggestion(next.get(), householdTime.now(event.householdId())));
            return Outcome.applied("step " + event.nextStepId());
        });
    }

    private static boolean isLaundry(NextStep step) {
        return step.taskTitle().toLowerCase(Locale.ROOT).contains("laundry");
    }

    private static ActionResult.Suggestion suggestion(NextStep step, LocalDateTime now) {
        LocalDateTime remindAt = now.plusMinutes(REMIND_AFTER_MINUTES).truncatedTo(ChronoUnit.MINUTES);
        String title = step.stepTitle() + " (" + step.taskTitle() + ")";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", title.length() <= MAX_TITLE_LENGTH ? title : title.substring(0, MAX_TITLE_LENGTH));
        body.put("dueDate", remindAt.toLocalDate().toString());
        body.put("dueTime", remindAt.toLocalTime().toString());
        body.put("reminderOffsetMinutes", TASK_REMINDER_OFFSET_MINUTES);
        body.put("priority", "MEDIUM");
        return new ActionResult.Suggestion(TYPE,
                "Remind you to " + step.stepTitle().toLowerCase(Locale.ROOT) + " in " + REMIND_AFTER_MINUTES
                        + " min?",
                Map.of("method", "POST", "path", "/tasks", "body", body));
    }
}
