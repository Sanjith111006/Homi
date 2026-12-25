package com.homi.wardrobe.application;

import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.GarmentTags;
import com.homi.wardrobe.domain.ImageFormats.Format;
import java.util.Optional;

/** Port for reading a garment's tags from its photo with a vision model (ADR 0032). */
interface GarmentAnalyzer {

    /** Empty when the model is off, unreachable or gave no usable answer. Never throws for those. */
    Optional<GarmentTags> analyse(ClothingCategory category, Optional<ClothingType> type, byte[] photo, Format format);
}
