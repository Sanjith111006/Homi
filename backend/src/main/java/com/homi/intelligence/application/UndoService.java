package com.homi.intelligence.application;

import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.ForbiddenException;
import com.homi.common.error.NotFoundException;
import com.homi.common.security.HouseholdContext;
import com.homi.intelligence.domain.ActionBatch;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.intelligence.persistence.ActionBatchChangeRepository;
import com.homi.intelligence.persistence.ActionBatchRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code POST /action-batches/{id}/undo} (API.md §8.11, DESIGN §7.13): reverses every change of a
 * batch, newest first, in one transaction, so an undo is never half-done. Allowed for the user who
 * triggered the action and for the Owner, within the undo window (AD7).
 */
@Service
public class UndoService {

    private static final Logger log = LoggerFactory.getLogger(UndoService.class);

    private final ActionBatchRepository batches;
    private final ActionBatchChangeRepository changes;
    private final List<ChangeReverter> reverters;
    private final Clock clock;

    UndoService(ActionBatchRepository batches, ActionBatchChangeRepository changes, List<ChangeReverter> reverters,
                Clock clock) {
        this.batches = batches;
        this.changes = changes;
        this.reverters = List.copyOf(reverters);
        this.clock = clock;
    }

    /** @return the summaries of the reversed changes, in the order they were reversed */
    @Transactional
    public List<String> undo(HouseholdContext context, UUID actionBatchId) {
        UUID householdId = context.requireHouseholdId();
        ActionBatch batch = batches.findForUndo(actionBatchId, householdId).orElseThrow(NotFoundException::new);
        boolean isTrigger = batch.getUserId().map(context.userId()::equals).orElse(false);
        if (!isTrigger && !context.isOwner()) {
            throw new ForbiddenException(ErrorCode.FORBIDDEN_ACTION);
        }
        Instant now = clock.instant();
        if (batch.isUndone() || batch.isExpiredAt(now)) {
            throw new ConflictException(ErrorCode.UNDO_EXPIRED);
        }
        List<ActionBatchChange> newestFirst = changes.findByActionBatchIdOrderBySeqDesc(batch.getId());
        List<ChangeReverter> plan = newestFirst.stream().map(this::reverterFor).toList();
        for (int i = 0; i < newestFirst.size(); i++) {
            plan.get(i).revert(householdId, context.userId(), newestFirst.get(i));
        }
        batch.markUndone(now);
        return newestFirst.stream().map(ActionBatchChange::getSummary).toList();
    }

    /** Every change is checked before any is reversed, so an unsupported one changes nothing. */
    private ChangeReverter reverterFor(ActionBatchChange change) {
        Optional<ChangeReverter> reverter = reverters.stream().filter(candidate -> candidate.supports(change))
                .findFirst();
        if (reverter.isEmpty()) {
            log.warn("No undo for {} {} on {} in batch {}", change.getModule(), change.getChangeType(),
                    change.getTargetTable(), change.getActionBatchId());
            throw new ConflictException(ErrorCode.UNDO_CONFLICT);
        }
        return reverter.get();
    }
}
