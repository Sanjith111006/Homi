package com.homi.wardrobe.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Everything read from a clothing photo (ADR 0032). The category and type are not here: the user picks them.
 *
 * @param needsReview the tags are partly a guess, so the UI asks the user to check them
 */
public record GarmentTags(Optional<String> garmentType, ClothingColour colour, Pattern pattern,
                          Set<Occasion> occasions, Set<Season> seasons, Warmth warmth, boolean rainReady,
                          TagSource source, boolean needsReview) {

    public static final int MAX_TYPE_LENGTH = 40;

    public GarmentTags {
        Objects.requireNonNull(garmentType);
        Objects.requireNonNull(colour);
        Objects.requireNonNull(pattern);
        Objects.requireNonNull(warmth);
        Objects.requireNonNull(source);
        occasions = Set.copyOf(occasions);
        seasons = Set.copyOf(seasons);
        if (occasions.isEmpty() || seasons.isEmpty()) {
            throw new IllegalArgumentException("Tags need at least one occasion and season");
        }
    }
}
