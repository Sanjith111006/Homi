package com.homi.wardrobe.application;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.common.error.NotFoundException;
import com.homi.common.error.ValidationException;
import com.homi.wardrobe.application.ImageStorage.ImageStorageException;
import com.homi.wardrobe.application.ImageStorage.StoredImage;
import com.homi.wardrobe.application.WardrobeViews.ClothingItemView;
import com.homi.wardrobe.application.WardrobeViews.PhotoResult;
import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingColour;
import com.homi.wardrobe.domain.ClothingItem;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.ImageFormats;
import com.homi.wardrobe.domain.ImageFormats.Format;
import com.homi.wardrobe.domain.Occasion;
import com.homi.wardrobe.domain.Outfit;
import com.homi.wardrobe.domain.OutfitEngine;
import com.homi.wardrobe.domain.Season;
import com.homi.wardrobe.domain.Warmth;
import com.homi.wardrobe.persistence.ClothingItemRepository;
import com.homi.wardrobe.persistence.OutfitRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Clothing items and their photos (FR-WARD-01/02/03, API.md §8.9). Every operation is scoped by
 * household and user: a wardrobe is private to its owner.
 */
@Service
public class WardrobeService {

    private static final Logger log = LoggerFactory.getLogger(WardrobeService.class);

    private final ClothingItemRepository items;
    private final OutfitRepository outfits;
    private final ImageStorage images;
    private final WardrobeMapper mapper;
    private final GarmentAnalysis analysis;
    private final TransactionTemplate transaction;

    WardrobeService(ClothingItemRepository items, OutfitRepository outfits, ImageStorage images,
                    WardrobeMapper mapper, GarmentAnalysis analysis, PlatformTransactionManager transactionManager) {
        this.items = items;
        this.outfits = outfits;
        this.images = images;
        this.mapper = mapper;
        this.analysis = analysis;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    /** Writable fields of {@code ClothingItem}; null fields are left unchanged on update. */
    public record ItemFields(Optional<String> name, ClothingCategory category, ClothingType type,
                             ClothingColour colour, Set<Occasion> occasions, Set<Season> seasons, Warmth warmth, Boolean rainReady) {
    }

    /**
     * Filters of {@code GET /wardrobe/items}; an empty set means "any". Types narrow only their own
     * category: tops and outerwear with blazers gives every top and the blazers.
     */
    public record ItemFilter(Set<ClothingCategory> categories, Set<ClothingType> types, Set<ClothingColour> colours,
                             Set<Occasion> occasions) {

        boolean matchesKind(ClothingItem item) {
            Set<ClothingType> narrowed = types == null ? Set.of() : types.stream()
                    .filter(type -> type.category() == item.getCategory()).collect(Collectors.toSet());
            if (!narrowed.isEmpty()) {
                return item.getClothingType().filter(narrowed::contains).isPresent();
            }
            return isEmpty(categories) ? isEmpty(types) : categories.contains(item.getCategory());
        }
    }

    /** Newest first, filtered; the caller pages the result. */
    @Transactional(readOnly = true)
    public List<ClothingItemView> list(UUID householdId, UUID userId, ItemFilter filter) {
        return items.findByHouseholdIdAndUserIdOrderByCreatedAtDescIdAsc(householdId, userId).stream()
                .filter(item -> filter.matchesKind(item))
                .filter(item -> isEmpty(filter.colours()) || filter.colours().contains(item.getColour()))
                .filter(item -> isEmpty(filter.occasions())
                        || item.getOccasions().stream().anyMatch(filter.occasions()::contains))
                .map(mapper::view)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClothingItemView get(UUID householdId, UUID userId, UUID itemId) {
        return mapper.view(find(householdId, userId, itemId));
    }

    @Transactional
    public ClothingItemView create(UUID householdId, UUID userId, ItemFields fields) {
        requireField(fields.category(), "category");
        requireField(fields.colour(), "colour");
        requireField(isEmpty(fields.occasions()) ? null : fields.occasions(), "occasions");
        Set<Season> seasons = isEmpty(fields.seasons()) ? Set.of(Season.ALL) : fields.seasons();
        ClothingItem item = new ClothingItem(householdId, userId, fields.category(), fields.colour(),
                fields.occasions(), seasons);
        applyType(item, fields.type());
        item.rename(cleanName(fields.name()));
        applyWeatherTags(item, fields);
        return mapper.view(items.save(item));
    }

    /**
     * ADR 0032: adds an item from its photo, category and type; every other tag is read from the
     * photo. The analysis and the upload run outside any transaction, and neither can lose the item:
     * an unreadable photo gives safe tags marked for review, and a failed upload is reported like
     * {@link #uploadPhoto}.
     */
    public PhotoResult createFromPhoto(UUID householdId, UUID userId, ClothingCategory category,
                                       Optional<ClothingType> type, byte[] bytes) {
        requireField(category, "category");
        type.ifPresent(value -> requireKindOf(value, category));
        Format format = checkedFormat(bytes);
        ClothingItem item = items.save(ClothingItem.fromPhoto(householdId, userId, category, type,
                analysis.analyse(category, type, bytes, format)));
        return uploadPhoto(householdId, userId, item.getId(), bytes);
    }

    private static void applyType(ClothingItem item, ClothingType type) {
        if (type != null) {
            requireKindOf(type, item.getCategory());
            item.changeType(type);
        }
    }

    private static void requireKindOf(ClothingType type, ClothingCategory category) {
        if (type.category() != category) {
            throw ValidationException.ofField("clothingType", "INVALID", "This type belongs to another category.");
        }
    }

    private static void applyWeatherTags(ClothingItem item, ItemFields fields) {
        if (fields.warmth() != null) {
            item.changeWarmth(fields.warmth());
        }
        if (fields.rainReady() != null) {
            item.changeRainReady(fields.rainReady());
        }
    }

    @Transactional
    public ClothingItemView update(UUID householdId, UUID userId, UUID itemId, ItemFields fields) {
        ClothingItem item = find(householdId, userId, itemId);
        if (fields.name() != null) {
            item.rename(cleanName(fields.name()));
        }
        if (fields.category() != null) {
            item.changeCategory(fields.category());
        }
        applyType(item, fields.type());
        if (fields.colour() != null) {
            item.changeColour(fields.colour());
        }
        if (fields.occasions() != null) {
            requireField(fields.occasions().isEmpty() ? null : fields.occasions(), "occasions");
            item.changeOccasions(fields.occasions());
        }
        if (fields.seasons() != null) {
            requireField(fields.seasons().isEmpty() ? null : fields.seasons(), "seasons");
            item.changeSeasons(fields.seasons());
        }
        applyWeatherTags(item, fields);
        item.confirmTags();
        return mapper.view(item);
    }

    /**
     * Deletes the item, removes it from its outfits, deletes outfits that are no longer valid
     * combinations, and deletes the photo after commit (API.md §8.9).
     */
    @Transactional
    public void delete(UUID householdId, UUID userId, UUID itemId) {
        ClothingItem item = find(householdId, userId, itemId);
        List<Outfit> affected = outfits.findContainingItem(householdId, userId, itemId);
        Set<UUID> remainingIds = affected.stream()
                .flatMap(outfit -> outfit.getItemIds().stream())
                .filter(id -> !id.equals(itemId))
                .collect(Collectors.toSet());
        Map<UUID, ClothingItem> remaining = items.findByHouseholdIdAndUserIdAndIdIn(householdId, userId, remainingIds)
                .stream().collect(Collectors.toMap(ClothingItem::getId, Function.identity()));
        for (Outfit outfit : affected) {
            outfit.removeItem(itemId);
            List<OutfitEngine.Piece> pieces = outfit.getItemIds().stream()
                    .map(remaining::get)
                    .filter(java.util.Objects::nonNull)
                    .map(WardrobeMapper::piece)
                    .toList();
            if (!OutfitEngine.isValidOutfit(pieces, outfit.getOccasion())) {
                outfits.delete(outfit);
            }
        }
        item.getPhotoPublicId().ifPresent(this::deletePhotoAfterCommit);
        items.delete(item);
    }

    /**
     * FR-WARD-02: stores or replaces the photo. The upload runs outside any transaction; when it
     * fails upstream the item is returned unchanged with {@code uploadFailed} (PRD INT-02).
     */
    public PhotoResult uploadPhoto(UUID householdId, UUID userId, UUID itemId, byte[] bytes) {
        Format format = checkedFormat(bytes);
        ClothingItemView current = transaction.execute(status -> get(householdId, userId, itemId));

        StoredImage stored;
        try {
            stored = images.upload(ImageStorage.Folder.WARDROBE, householdId, itemId, bytes, format);
        } catch (ImageStorageException e) {
            log.warn("Wardrobe photo upload failed: {}", e.getMessage());
            return new PhotoResult(current, true);
        }
        try {
            return new PhotoResult(transaction.execute(status -> {
                ClothingItem item = find(householdId, userId, itemId);
                item.getPhotoPublicId().ifPresent(this::deletePhotoAfterCommit);
                item.attachPhoto(stored.publicId(), stored.url());
                return mapper.view(item);
            }), false);
        } catch (RuntimeException e) {
            // The item was deleted meanwhile, or saving failed: the new photo is an orphan.
            images.delete(stored.publicId());
            throw e;
        }
    }

    @Transactional
    public ClothingItemView removePhoto(UUID householdId, UUID userId, UUID itemId) {
        ClothingItem item = find(householdId, userId, itemId);
        item.getPhotoPublicId().ifPresent(this::deletePhotoAfterCommit);
        item.removePhoto();
        return mapper.view(item);
    }

    private static Format checkedFormat(byte[] bytes) {
        if (bytes.length > ImageFormats.MAX_BYTES) {
            throw new HomiException(ErrorCode.FILE_TOO_LARGE, ErrorCode.FILE_TOO_LARGE.defaultDetail());
        }
        return ImageFormats.detect(bytes).orElseThrow(() ->
                new HomiException(ErrorCode.UNSUPPORTED_FILE_TYPE, ErrorCode.UNSUPPORTED_FILE_TYPE.defaultDetail()));
    }

    private ClothingItem find(UUID householdId, UUID userId, UUID itemId) {
        return items.findByIdAndHouseholdIdAndUserId(itemId, householdId, userId)
                .orElseThrow(NotFoundException::new);
    }

    /** Photos are deleted only once the change is committed, so a rollback never loses one. */
    private void deletePhotoAfterCommit(String publicId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                images.delete(publicId);
            }
        });
    }

    private static String cleanName(Optional<String> name) {
        if (name == null || name.isEmpty() || name.get().isBlank()) {
            return null;
        }
        String trimmed = name.get().strip();
        if (trimmed.length() > ClothingItem.MAX_NAME_LENGTH) {
            throw ValidationException.ofField("name", "TOO_LONG", "Use at most 60 characters.");
        }
        return trimmed;
    }

    private static void requireField(Object value, String field) {
        if (value == null) {
            throw ValidationException.ofField(field, "REQUIRED", "This field is required.");
        }
    }

    private static boolean isEmpty(Set<?> values) {
        return values == null || values.isEmpty();
    }
}
