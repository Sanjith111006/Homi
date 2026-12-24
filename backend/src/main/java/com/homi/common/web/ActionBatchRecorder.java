package com.homi.common.web;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Action batches for undo and linked changes (API.md §9.1, ARCHITECTURE.md §4.4). Implemented by
 * the {@code intelligence} module; declared here, next to {@link ActionResult}, so that modules
 * which return an {@code ActionResult} can use it without a dependency cycle with intelligence.
 *
 * <p>Typical use in a controller or service of an action that can trigger rules:
 *
 * <pre>{@code
 * UUID batchId = recorder.start(householdId, userId, Trigger.COOK_THIS);
 * MealPlanView plan = recipes.cookThis(..., batchId, ...);      // publishes events carrying batchId
 * return recorder.attach(ActionResult.of(response(plan)));       // adds linkedChanges and suggestions
 * }</pre>
 *
 * The current action is bound to the request thread; rules that run in the same thread (in the
 * transaction or after commit) add their changes and suggestions to it.
 */
public interface ActionBatchRecorder {

    /**
     * Starts the batch for the current user action and returns its ID, to pass to services and
     * events. The batch is stored at once, so rows written during the action (the pantry log) can
     * refer to it. A batch without changes is never part of a response.
     */
    UUID start(UUID householdId, UUID userId, Trigger trigger);

    /**
     * Records one change against a batch in the caller's transaction. For {@code UPDATE} and
     * {@code DELETE} changes {@code previousState} holds the fields needed to restore the row.
     */
    void record(UUID actionBatchId, RecordedChange change);

    /** Adds a follow-up that needs the user's confirmation (R4, R7, R10) to the current action's response. */
    void suggest(ActionResult.Suggestion suggestion);

    /**
     * Ends the current action and returns {@code result} with its linked changes and suggestions
     * added. Returns {@code result} unchanged when nothing was recorded.
     */
    <T> ActionResult<T> attach(ActionResult<T> result);

    /** DATABASE.md §4.10 {@code action_batches.trigger}. */
    enum Trigger {
        COOK_THIS, COOK_CONFIRMED, SHOPPING_COMPLETED, PANTRY_ADJUSTED, TASK_COMPLETED, OUTFIT_WORN
    }

    /** DATABASE.md §4.10 {@code action_batch_changes.module}. */
    enum ChangeModule {
        TASKS, PANTRY, RECIPES, SHOPPING, WARDROBE
    }

    /** DATABASE.md §4.10 {@code action_batch_changes.change_type}. */
    enum ChangeType {
        CREATE, UPDATE, DELETE
    }

    /**
     * @param targetTable   table of the changed row, e.g. {@code shopping_items}
     * @param previousState null for {@code CREATE}; required otherwise
     * @param summary       user-facing line for the linked-change toast, at most 200 characters
     * @param targetPath    in-app route of the changed item, starting with {@code /}
     */
    record RecordedChange(ChangeModule module, ChangeType type, String targetTable, UUID targetId,
                          Map<String, Object> previousState, String summary, String targetPath) {

        public RecordedChange {
            Objects.requireNonNull(module);
            Objects.requireNonNull(type);
            Objects.requireNonNull(targetTable);
            Objects.requireNonNull(targetId);
            Objects.requireNonNull(summary);
            if ((type == ChangeType.CREATE) != (previousState == null)) {
                throw new IllegalArgumentException("previousState is given exactly for UPDATE and DELETE");
            }
        }

        public static RecordedChange created(ChangeModule module, String targetTable, UUID targetId, String summary,
                                             String targetPath) {
            return new RecordedChange(module, ChangeType.CREATE, targetTable, targetId, null, summary, targetPath);
        }
    }
}
