package com.homi.intelligence.application;

import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.wardrobe.application.OutfitCommandService;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Undoes "Wear today": the wardrobe module restores the last-worn dates it recorded. */
@Component
class OutfitWearReverter implements ChangeReverter {

    private final OutfitCommandService outfits;

    OutfitWearReverter(OutfitCommandService outfits) {
        this.outfits = outfits;
    }

    @Override
    public boolean supports(ActionBatchChange change) {
        return change.getModule() == ChangeModule.WARDROBE
                && OutfitCommandService.WEAR_TARGET_TABLE.equals(change.getTargetTable());
    }

    @Override
    public void revert(UUID householdId, UUID userId, ActionBatchChange change) {
        outfits.undoWear(householdId, change.getTargetId(), change.getPreviousState());
    }
}
