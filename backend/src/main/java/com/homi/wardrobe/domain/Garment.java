package com.homi.wardrobe.domain;

import com.homi.wardrobe.domain.OutfitEngine.Piece;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** A clothing item as the {@link Stylist} and {@link TripPlanner} see it. */
public record Garment(Piece piece, String label, Optional<Pattern> pattern, Warmth warmth, boolean rainReady,
                      boolean needsReview) {

    public Garment {
        Objects.requireNonNull(piece);
        Objects.requireNonNull(label);
        Objects.requireNonNull(pattern);
        Objects.requireNonNull(warmth);
    }

    public ClothingCategory category() {
        return piece.category();
    }

    public Optional<ClothingType> type() {
        return piece.type();
    }

    boolean isJewellery() {
        return type().filter(ClothingType::isJewellery).isPresent();
    }

    public ClothingColour colour() {
        return piece.colour();
    }

    boolean isPatterned() {
        return pattern.filter(value -> value != Pattern.SOLID).isPresent();
    }

    /** Warmth of an item tagged before warmth existed, from its category and seasons. */
    public static Warmth defaultWarmth(ClothingCategory category, Set<Season> seasons) {
        boolean winter = seasons.contains(Season.WINTER);
        boolean summer = seasons.contains(Season.SUMMER);
        if (category == ClothingCategory.OUTERWEAR) {
            return winter && !summer ? Warmth.WARM : Warmth.MEDIUM;
        }
        if (winter && !summer && !seasons.contains(Season.MONSOON)) {
            return Warmth.WARM;
        }
        return summer && !winter ? Warmth.LIGHT : Warmth.MEDIUM;
    }
}
