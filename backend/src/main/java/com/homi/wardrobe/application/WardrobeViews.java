package com.homi.wardrobe.application;

import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingColour;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.Occasion;
import com.homi.wardrobe.domain.Pattern;
import com.homi.wardrobe.domain.Season;
import com.homi.wardrobe.domain.TagSource;
import com.homi.wardrobe.domain.Warmth;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Read models of the wardrobe module, shaped like the API.md §7.7 resources so other modules (the
 * Morning Briefing) can return them as they are. Enum values are plain strings so callers never
 * depend on {@code wardrobe.domain}; the {@code @Schema} annotations give the contract their enum types.
 */
public final class WardrobeViews {

    private WardrobeViews() {
    }

    /** API.md §7.7 {@code ClothingItem}. */
    @Schema(name = "ClothingItem")
    public record ClothingItemView(
            UUID id,
            @Nullable String name,
            @Schema(implementation = ClothingCategory.class) String category,
            @Nullable @Schema(implementation = ClothingType.class) String clothingType,
            @Schema(implementation = ClothingColour.class) String colour,
            @ArraySchema(schema = @Schema(implementation = Occasion.class)) List<String> occasions,
            @ArraySchema(schema = @Schema(implementation = Season.class)) List<String> seasons,
            @Nullable String photoUrl,
            @Nullable String thumbnailUrl,
            @Nullable LocalDate lastWornOn,
            Instant createdAt,
            @Nullable String garmentType,
            @Nullable @Schema(implementation = Pattern.class) String pattern,
            @Schema(implementation = Warmth.class) String warmth,
            boolean rainReady,
            @Schema(implementation = TagSource.class) String tagSource,
            boolean needsReview) {
    }

    /** API.md §7.7 {@code OutfitSuggestion}; {@code score} is 0–100. */
    @Schema(name = "OutfitSuggestion")
    public record OutfitSuggestionView(
            List<ClothingItemView> items,
            @Schema(implementation = Occasion.class) String occasion,
            int score,
            String reason) {
    }

    /** API.md §7.7 {@code Outfit}. */
    @Schema(name = "Outfit")
    public record OutfitView(
            UUID id,
            List<ClothingItemView> items,
            @Schema(implementation = Occasion.class) String occasion,
            boolean saved,
            @Nullable LocalDate lastWornOn,
            Instant createdAt) {
    }

    /** API.md §7.7 {@code OutfitSuggestionsResponse} without the weather, which the API layer adds. */
    public record SuggestionsView(List<OutfitSuggestionView> suggestions, List<String> missingCategories) {
    }

    /** Result of a photo upload: the item, and whether the upload failed upstream (PRD INT-02). */
    public record PhotoResult(ClothingItemView item, boolean uploadFailed) {
    }
}
