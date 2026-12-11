package com.homi.wardrobe.application;

import com.homi.wardrobe.application.WardrobeViews.OutfitSuggestionView;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Public query interface of the wardrobe module (API.md §9.1). */
public interface OutfitQueryService {

    /**
     * The best outfit for today, for the Morning Briefing (FR-INT-04): College/Office on weekdays,
     * Casual at weekends [ASSUMPTION], any season. Empty when the user cannot make one.
     */
    Optional<OutfitSuggestionView> suggestionFor(UUID householdId, UUID userId, LocalDate today);
}
