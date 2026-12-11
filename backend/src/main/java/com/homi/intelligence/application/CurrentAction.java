package com.homi.intelligence.application;

import com.homi.common.web.ActionBatchRecorder.Trigger;
import com.homi.common.web.ActionResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The user action handled on the current request thread: its batch and the linked changes and
 * suggestions collected for its response. Cleared at the end of every request by
 * {@code CurrentActionFilter}, so nothing leaks to the next request on a pooled thread.
 */
public final class CurrentAction {

    private static final ThreadLocal<CurrentAction> HOLDER = new ThreadLocal<>();

    private final UUID batchId;
    private final UUID householdId;
    private final UUID userId;
    private final Trigger trigger;
    private final Instant startedAt;
    private final List<ActionResult.Change> changes = new ArrayList<>();
    private final List<ActionResult.Suggestion> suggestions = new ArrayList<>();
    private boolean stored;

    private CurrentAction(UUID batchId, UUID householdId, UUID userId, Trigger trigger, Instant startedAt) {
        this.batchId = batchId;
        this.householdId = householdId;
        this.userId = userId;
        this.trigger = trigger;
        this.startedAt = startedAt;
    }

    static CurrentAction begin(UUID batchId, UUID householdId, UUID userId, Trigger trigger, Instant startedAt) {
        CurrentAction action = new CurrentAction(batchId, householdId, userId, trigger, startedAt);
        HOLDER.set(action);
        return action;
    }

    /** The current action, or one without a batch for suggestions of an action that started none. */
    static CurrentAction getOrBeginWithoutBatch() {
        CurrentAction action = HOLDER.get();
        return action != null ? action : begin(null, null, null, null, null);
    }

    static Optional<CurrentAction> get() {
        return Optional.ofNullable(HOLDER.get());
    }

    /** Forgets the current action of this thread. */
    public static void clear() {
        HOLDER.remove();
    }

    boolean hasBatch(UUID id) {
        return batchId != null && batchId.equals(id);
    }

    UUID batchId() {
        return batchId;
    }

    UUID householdId() {
        return householdId;
    }

    UUID userId() {
        return userId;
    }

    Trigger trigger() {
        return trigger;
    }

    Instant startedAt() {
        return startedAt;
    }

    boolean isStored() {
        return stored;
    }

    void markStored() {
        stored = true;
    }

    void addChange(ActionResult.Change change) {
        changes.add(change);
    }

    void addSuggestion(ActionResult.Suggestion suggestion) {
        suggestions.add(suggestion);
    }

    List<ActionResult.Change> changes() {
        return List.copyOf(changes);
    }

    List<ActionResult.Suggestion> suggestions() {
        return List.copyOf(suggestions);
    }
}
