package com.homi.wardrobe.domain;

/**
 * How much a trip's bag holds, in space units (see {@link TripPlanner}), and how strongly the
 * planner re-wears what is already packed.
 */
public enum BagSize {
    DAYPACK(10, 14), BACKPACK(22, 8), SUITCASE(45, 3);

    private final int capacity;
    private final int reuseWeight;

    BagSize(int capacity, int reuseWeight) {
        this.capacity = capacity;
        this.reuseWeight = reuseWeight;
    }

    public int capacity() {
        return capacity;
    }

    int reuseWeight() {
        return reuseWeight;
    }
}
