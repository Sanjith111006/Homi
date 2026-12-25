package com.homi.wardrobe.domain;

/**
 * DATABASE.md §2.5 {@code clothing_category} (FR-WARD-01): the part a piece plays in an outfit.
 * What exactly it is, such as a crop top or a blazer, is its {@link ClothingType}.
 */
public enum ClothingCategory {
    TOP, BOTTOM, DRESS, KURTA_SET, OUTERWEAR, FOOTWEAR, ACCESSORY;

    /** Worn instead of a top and a bottom. */
    public boolean isOnePiece() {
        return this == DRESS || this == KURTA_SET;
    }
}
