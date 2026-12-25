package com.homi.wardrobe.application;

import com.homi.wardrobe.application.WardrobeViews.ClothingItemView;
import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingItem;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.Garment;
import com.homi.wardrobe.domain.OutfitEngine.Piece;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Maps wardrobe entities to the views and to the outfit engine's {@link Piece}s. */
@Component
class WardrobeMapper {

    private final ImageStorage images;

    WardrobeMapper(ImageStorage images) {
        this.images = images;
    }

    ClothingItemView view(ClothingItem item) {
        String photoUrl = item.getPhotoUrl().orElse(null);
        String thumbnailUrl = item.getPhotoPublicId()
                .map(publicId -> images.thumbnailUrl(publicId, photoUrl))
                .orElse(null);
        return new ClothingItemView(item.getId(), item.getName().orElse(null), item.getCategory().name(),
                item.getClothingType().map(Enum::name).orElse(null),
                item.getColour().name(), names(item.getOccasions()), names(item.getSeasons()), photoUrl,
                thumbnailUrl, item.getLastWornOn().orElse(null), item.getCreatedAt(),
                item.getGarmentType().orElse(null), item.getPattern().map(Enum::name).orElse(null),
                item.getWarmth().name(), item.isRainReady(), item.getTagSource().name(), item.isNeedsReview());
    }

    static Piece piece(ClothingItem item) {
        return new Piece(item.getId(), item.getCategory(), item.getClothingType(), item.getColour(),
                item.getOccasions(), item.getSeasons(),
                item.getLastWornOn());
    }

    static Garment garment(ClothingItem item) {
        String label = item.getName().or(item::getGarmentType).orElseGet(() -> words(item.getColour()) + " "
                + item.getClothingType().map(ClothingType::words).orElseGet(() -> words(item.getCategory())));
        return new Garment(piece(item), label, item.getPattern(), item.getWarmth(), item.isRainReady(),
                item.isNeedsReview());
    }

    private static String words(Enum<?> value) {
        return value == ClothingCategory.FOOTWEAR ? "shoes" : value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static List<String> names(java.util.Set<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).toList();
    }
}
