package com.homi.intelligence.application;

import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionResult;
import com.homi.intelligence.domain.ActionBatch;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.intelligence.persistence.ActionBatchChangeRepository;
import com.homi.intelligence.persistence.ActionBatchRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implements {@link ActionBatchRecorder} (API.md §9.1). The batch row is written with its first
 * change, in the transaction of the action, so a rolled-back action leaves no batch behind.
 */
@Service
class DefaultActionBatchRecorder implements ActionBatchRecorder {

    private final ActionBatchRepository batches;
    private final ActionBatchChangeRepository changes;
    private final Clock clock;

    DefaultActionBatchRecorder(ActionBatchRepository batches, ActionBatchChangeRepository changes, Clock clock) {
        this.batches = batches;
        this.changes = changes;
        this.clock = clock;
    }

    @Override
    public UUID start(UUID householdId, UUID userId, Trigger trigger) {
        return CurrentAction.begin(UUID.randomUUID(), householdId, userId, trigger, clock.instant()).batchId();
    }

    @Override
    @Transactional
    public void record(UUID actionBatchId, RecordedChange change) {
        Optional<CurrentAction> current = CurrentAction.get().filter(action -> action.hasBatch(actionBatchId));
        if (current.isPresent() && !current.get().isStored()) {
            CurrentAction action = current.get();
            batches.save(new ActionBatch(action.batchId(), action.householdId(), action.userId(), action.trigger(),
                    action.startedAt()));
            action.markStored();
        } else if (current.isEmpty() && !batches.existsById(actionBatchId)) {
            throw new IllegalStateException("Changes can only be recorded against a started action batch");
        }
        int seq = Math.toIntExact(changes.countByActionBatchId(actionBatchId)) + 1;
        changes.save(new ActionBatchChange(actionBatchId, seq, change.module(), change.type(), change.targetTable(),
                change.targetId(), change.previousState(), change.summary(), clock.instant()));
        current.ifPresent(action -> action.addChange(new ActionResult.Change(change.module().name(),
                kind(change.type()), change.summary(), change.targetId(), change.targetPath())));
    }

    @Override
    public void suggest(ActionResult.Suggestion suggestion) {
        CurrentAction.getOrBeginWithoutBatch().addSuggestion(suggestion);
    }

    @Override
    public <T> ActionResult<T> attach(ActionResult<T> result) {
        Optional<CurrentAction> current = CurrentAction.get();
        CurrentAction.clear();
        if (current.isEmpty()) {
            return result;
        }
        CurrentAction action = current.get();
        ActionResult.LinkedChanges linked = result.linkedChanges();
        if (!action.changes().isEmpty()) {
            linked = new ActionResult.LinkedChanges(action.batchId(),
                    action.startedAt().plus(ActionBatch.UNDO_WINDOW), action.changes());
        }
        List<ActionResult.Suggestion> suggestions = new ArrayList<>(result.suggestions());
        suggestions.addAll(action.suggestions());
        return new ActionResult<>(result.data(), linked, List.copyOf(suggestions), result.warnings());
    }

    /** API.md §7.2 {@code kind}: {@code CREATED}, {@code UPDATED} or {@code DELETED}. */
    private static String kind(ChangeType type) {
        return switch (type) {
            case CREATE -> "CREATED";
            case UPDATE -> "UPDATED";
            case DELETE -> "DELETED";
        };
    }
}
