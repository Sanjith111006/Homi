package com.homi.wardrobe.application;

import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.GarmentTags;
import com.homi.wardrobe.domain.ImageFormats.Format;
import com.homi.wardrobe.domain.PhotoTagger;
import java.awt.image.BufferedImage;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Tags a clothing photo (ADR 0032): the vision model when it is on, else the photo's pixels, else
 * safe defaults marked for review. Adding clothes never depends on an outside service (INT-04).
 */
@Component
class GarmentAnalysis {

    private static final int SAMPLE_SIDE = 96;

    private final GarmentAnalyzer vision;

    GarmentAnalysis(GarmentAnalyzer vision) {
        this.vision = vision;
    }

    GarmentTags analyse(ClothingCategory category, Optional<ClothingType> type, byte[] photo, Format format) {
        return vision.analyse(category, type, photo, format).orElseGet(() -> fromPixels(category, type, photo));
    }

    private static GarmentTags fromPixels(ClothingCategory category, Optional<ClothingType> type, byte[] photo) {
        return PhotoPixels.decode(photo, SAMPLE_SIDE)
                .map(image -> PhotoTagger.tag(category, type, rgb(image), image.getWidth(), image.getHeight()))
                .orElseGet(() -> PhotoTagger.unknown(category, type));
    }

    private static int[] rgb(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
