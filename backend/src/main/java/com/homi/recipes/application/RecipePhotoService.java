package com.homi.recipes.application;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import com.homi.recipes.application.RecipeViews.RecipeDetail;
import com.homi.wardrobe.application.ImageStorage.StoredImage;
import com.homi.wardrobe.application.PhotoStorage;

import org.springframework.stereotype.Service;

/** {@code PUT /recipes/{id}/photo} (US-44, API.md §8.7). Not transactional: the upload is a slow outside call. */
@Service
public class RecipePhotoService {

    private final RecipeService recipes;
    private final PhotoStorage photos;

    RecipePhotoService(RecipeService recipes, PhotoStorage photos) {
        this.recipes = recipes;
        this.photos = photos;
    }

    /** @param uploadFailed the photo store failed, so the recipe is unchanged (PRD INT-02) */
    public record PhotoResult(RecipeDetail recipe, boolean uploadFailed) {
    }

    /** Stores or replaces the photo of a custom recipe. */
    public PhotoResult upload(UUID householdId, UUID userId, boolean callerIsOwner, UUID recipeId, byte[] bytes,
            LocalDate today) {
        recipes.requireEditable(householdId, userId, callerIsOwner, recipeId);
        Optional<StoredImage> stored = photos.storeRecipePhoto(householdId, recipeId, bytes);
        if (stored.isEmpty()) {
            return new PhotoResult(recipes.detail(householdId, userId, callerIsOwner, recipeId, null, today), true);
        }
        try {
            return new PhotoResult(recipes.attachPhoto(householdId, userId, callerIsOwner, recipeId, stored.get(),
                    today), false);
        } catch (RuntimeException e) {
            // The recipe was deleted or changed meanwhile: the new photo belongs to nothing.
            photos.delete(stored.get().publicId());
            throw e;
        }
    }
}
