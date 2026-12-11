package com.homi.wardrobe.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Read models of the wardrobe module, shaped like the API.md §7.7 resources so other modules (the
 * Morning Briefing) can return them as they are. Enum values are plain strings so callers never
 * depend on {@code wardrobe.domain}.
 */
public final class WardrobeViews {

    private WardrobeViews() {
    }

    /** API.md §7.7 {@code ClothingItem}. */
    public record ClothingItemView(UUID id, String name, String category, String colour, List<String> occasions,
                                   List<String> seasons, String photoUrl, String thumbnailUrl, LocalDate lastWornOn,
                                   Instant createdAt) {
    }

    /** API.md §7.7 {@code OutfitSuggestion}; {@code score} is 0–100. */
    public record OutfitSuggestionView(List<ClothingItemView> items, String occasion, int score, String reason) {
    }

    /** API.md §7.7 {@code Outfit}. */
    public record OutfitView(UUID id, List<ClothingItemView> items, String occasion, boolean saved,
                             LocalDate lastWornOn, Instant createdAt) {
    }

    /** API.md §7.7 {@code OutfitSuggestionsResponse} without the weather, which the API layer adds. */
    public record SuggestionsView(List<OutfitSuggestionView> suggestions, List<String> missingCategories) {
    }

    /** Result of a photo upload: the item, and whether the upload failed upstream (PRD INT-02). */
    public record PhotoResult(ClothingItemView item, boolean uploadFailed) {
    }
}
