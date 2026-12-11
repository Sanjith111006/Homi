package com.homi.wardrobe.application;

import java.util.Map;
import java.util.UUID;

/** Public command interface of the wardrobe module (API.md §9.1), used by undo in intelligence. */
public interface OutfitCommandService {

    /** {@code action_batch_changes.target_table} of a "Wear today" change; its target is the outfit. */
    String WEAR_TARGET_TABLE = "outfit_wears";

    /**
     * Reverses one "Wear today" (DESIGN §7.13): removes the wear and restores the items' previous
     * last-worn dates from {@code previousState}, as recorded by the wear. Runs in the caller's
     * transaction.
     */
    void undoWear(UUID householdId, UUID outfitId, Map<String, Object> previousState);
}
