package com.homi.wardrobe.application;

import com.homi.wardrobe.application.WardrobeViews.ClothingItemView;
import com.homi.wardrobe.domain.ClothingItem;
import com.homi.wardrobe.domain.OutfitEngine.Piece;
import java.util.List;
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
                item.getColour().name(), names(item.getOccasions()), names(item.getSeasons()), photoUrl,
                thumbnailUrl, item.getLastWornOn().orElse(null), item.getCreatedAt());
    }

    static Piece piece(ClothingItem item) {
        return new Piece(item.getId(), item.getCategory(), item.getColour(), item.getOccasions(), item.getSeasons(),
                item.getLastWornOn());
    }

    private static List<String> names(java.util.Set<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).toList();
    }
}
