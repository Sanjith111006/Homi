package com.homi.wardrobe.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** What the user wants from an outfit, after their words and chips have been understood. */
public record StyleRequest(Occasion occasion, Set<StylePriority> priorities, Optional<ClothingColour> colour) {

    public StyleRequest {
        Objects.requireNonNull(occasion);
        Objects.requireNonNull(colour);
        priorities = Set.copyOf(priorities);
    }

    public static StyleRequest forOccasion(Occasion occasion) {
        return new StyleRequest(occasion, Set.of(), Optional.empty());
    }

    boolean wants(StylePriority priority) {
        return priorities.contains(priority);
    }

    boolean hasWishes() {
        return !priorities.isEmpty() || colour.isPresent();
    }
}
