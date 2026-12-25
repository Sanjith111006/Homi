package com.homi.wardrobe.application;

import com.homi.wardrobe.domain.ImageFormats.Format;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development and test adapter: photos are written to a local folder and served under
 * {@code /dev-images/} (ARCHITECTURE.md §11.1). Never used in demo or prod.
 */
class LocalImageStorage implements ImageStorage {

    static final String URL_PREFIX = "/dev-images/";
    private static final Logger log = LoggerFactory.getLogger(LocalImageStorage.class);

    private final Path root;

    LocalImageStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    Path root() {
        return root;
    }

    @Override
    public StoredImage upload(Folder folder, UUID householdId, UUID itemId, byte[] bytes, Format format) {
        String publicId = householdId + "/" + itemId + "-" + UUID.randomUUID().toString().substring(0, 8) + "."
                + format.extension();
        try {
            Path file = resolve(publicId);
            Files.createDirectories(file.getParent());
            Files.write(file, bytes);
        } catch (IOException | UncheckedIOException e) {
            throw new ImageStorageException("Could not store the photo locally", e);
        }
        return new StoredImage(publicId, URL_PREFIX + publicId);
    }

    @Override
    public void delete(String publicId) {
        try {
            Files.deleteIfExists(resolve(publicId));
        } catch (IOException | RuntimeException e) {
            log.warn("Could not delete a local wardrobe photo: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String thumbnailUrl(String publicId, String photoUrl) {
        return photoUrl;
    }

    private Path resolve(String publicId) {
        Path file = root.resolve(publicId).normalize();
        if (!file.startsWith(root)) {
            throw new UncheckedIOException(new IOException("Photo path outside the image folder"));
        }
        return file;
    }
}
