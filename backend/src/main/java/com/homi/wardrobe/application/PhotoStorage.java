package com.homi.wardrobe.application;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.wardrobe.application.ImageStorage.Folder;
import com.homi.wardrobe.application.ImageStorage.ImageStorageException;
import com.homi.wardrobe.application.ImageStorage.StoredImage;
import com.homi.wardrobe.domain.ImageFormats;
import com.homi.wardrobe.domain.ImageFormats.Format;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Photo storage for other modules (API.md §9.1): the same checks and store as clothing photos.
 * Used by {@code recipes} for custom recipe photos.
 */
@Component
public class PhotoStorage {

    private static final Logger log = LoggerFactory.getLogger(PhotoStorage.class);

    private final ImageStorage images;

    PhotoStorage(ImageStorage images) {
        this.images = images;
    }

    /**
     * Checks size and real file type, then stores the photo. Call it outside any transaction.
     *
     * @return empty when the store failed upstream, so the caller can carry on without a photo (PRD INT-02)
     * @throws HomiException {@code FILE_TOO_LARGE} or {@code UNSUPPORTED_FILE_TYPE}
     */
    public Optional<StoredImage> storeRecipePhoto(UUID householdId, UUID recipeId, byte[] bytes) {
        if (bytes.length > ImageFormats.MAX_BYTES) {
            throw new HomiException(ErrorCode.FILE_TOO_LARGE, ErrorCode.FILE_TOO_LARGE.defaultDetail());
        }
        Format format = ImageFormats.detect(bytes).orElseThrow(() ->
                new HomiException(ErrorCode.UNSUPPORTED_FILE_TYPE, ErrorCode.UNSUPPORTED_FILE_TYPE.defaultDetail()));
        try {
            return Optional.of(images.upload(Folder.RECIPES, householdId, recipeId, bytes, format));
        } catch (ImageStorageException e) {
            log.warn("Recipe photo upload failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void delete(String publicId) {
        images.delete(publicId);
    }

    /** Deletes the photo once the current transaction commits, so a rollback never loses one. */
    public void deleteAfterCommit(String publicId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                images.delete(publicId);
            }
        });
    }
}
