package com.homi.wardrobe.application;

import com.homi.wardrobe.domain.ImageFormats.Format;
import java.util.UUID;

/**
 * Port for clothing and recipe photos (ARCHITECTURE.md §11.1, D5 / ADR 0011): Cloudinary in demo and prod, the
 * local file system in dev and tests. Calls are never made inside a database transaction.
 */
public interface ImageStorage {

    /**
     * Stores the photo and returns where it lives.
     *
     * @throws ImageStorageException when the store cannot be reached or refuses the file
     */
    StoredImage upload(Folder folder, UUID householdId, UUID itemId, byte[] bytes, Format format);

    /** Deletes a stored photo. Failures are logged, never thrown: an orphaned photo is harmless. */
    void delete(String publicId);

    /** URL of the small version shown in grids (S24). */
    String thumbnailUrl(String publicId, String photoUrl);

    /** The household's subfolder a photo goes into (API.md §10.3). */
    enum Folder {
        WARDROBE, RECIPES
    }

    /** @param url delivery URL of the photo shown on the item screen */
    record StoredImage(String publicId, String url) {
    }

    class ImageStorageException extends RuntimeException {

        public ImageStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
