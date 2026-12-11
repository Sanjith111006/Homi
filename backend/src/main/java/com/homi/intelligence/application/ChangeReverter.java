package com.homi.intelligence.application;

import com.homi.intelligence.domain.ActionBatchChange;
import java.util.UUID;

/**
 * Reverses one kind of recorded change through the owning module's public interface (API.md
 * §9.1). Throws {@code ConflictException(UNDO_CONFLICT)} when the target changed since, so the
 * whole undo rolls back.
 */
interface ChangeReverter {

    boolean supports(ActionBatchChange change);

    void revert(UUID householdId, ActionBatchChange change);
}
