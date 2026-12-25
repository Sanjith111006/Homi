package com.homi.wardrobe.domain;

/** Where an item's tags came from: typed by the user, the vision model, or the photo's pixels (ADR 0032). */
public enum TagSource {
    MANUAL, AI, PHOTO
}
