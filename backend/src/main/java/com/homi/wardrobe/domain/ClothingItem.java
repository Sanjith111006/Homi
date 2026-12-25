package com.homi.wardrobe.domain;

import com.homi.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** DATABASE.md §4.8 {@code clothing_items}: one piece of a user's private wardrobe (FR-WARD-01). */
@Entity
@Table(name = "clothing_items")
@EntityListeners(AuditingEntityListener.class)
public class ClothingItem extends AssignedIdEntity {

    public static final int MAX_NAME_LENGTH = 60;

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClothingCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "clothing_type")
    private ClothingType clothingType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClothingColour colour;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> occasions = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> seasons = new ArrayList<>();

    @Column(name = "photo_public_id")
    private String photoPublicId;

    @Column(name = "photo_url")
    private String photoUrl;

    @Column(name = "last_worn_on")
    private LocalDate lastWornOn;

    @Column(name = "garment_type")
    private String garmentType;

    @Enumerated(EnumType.STRING)
    private Pattern pattern;

    @Enumerated(EnumType.STRING)
    private Warmth warmth;

    @Column(name = "rain_ready", nullable = false)
    private boolean rainReady;

    @Enumerated(EnumType.STRING)
    @Column(name = "tag_source", nullable = false)
    private TagSource tagSource = TagSource.MANUAL;

    @Column(name = "needs_review", nullable = false)
    private boolean needsReview;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ClothingItem() {
    }

    public ClothingItem(UUID householdId, UUID userId, ClothingCategory category, ClothingColour colour,
                        Collection<Occasion> occasions, Collection<Season> seasons) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.userId = Objects.requireNonNull(userId);
        changeCategory(category);
        changeColour(colour);
        changeOccasions(occasions);
        changeSeasons(seasons);
    }

    /** ADR 0032: an item whose tags were read from its photo; only the category and type are the user's. */
    public static ClothingItem fromPhoto(UUID householdId, UUID userId, ClothingCategory category,
                                         Optional<ClothingType> type, GarmentTags tags) {
        ClothingItem item = new ClothingItem(householdId, userId, category, tags.colour(), tags.occasions(),
                tags.seasons());
        type.ifPresent(item::changeType);
        item.garmentType = tags.garmentType().orElse(null);
        item.pattern = tags.pattern();
        item.warmth = tags.warmth();
        item.rainReady = tags.rainReady();
        item.tagSource = tags.source();
        item.needsReview = tags.needsReview();
        return item;
    }

    public void changeWarmth(Warmth newWarmth) {
        this.warmth = Objects.requireNonNull(newWarmth);
    }

    public void changeRainReady(boolean isRainReady) {
        this.rainReady = isRainReady;
    }

    /** The user saved the item's form, so its tags are no longer a guess. */
    public void confirmTags() {
        this.needsReview = false;
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public void changeCategory(ClothingCategory newCategory) {
        this.category = Objects.requireNonNull(newCategory);
        if (clothingType != null && clothingType.category() != newCategory) {
            this.clothingType = null;
        }
    }

    /** @throws IllegalArgumentException when the type belongs to another category */
    public void changeType(ClothingType newType) {
        if (newType.category() != category) {
            throw new IllegalArgumentException(newType + " is not a kind of " + category);
        }
        this.clothingType = newType;
    }

    public void changeColour(ClothingColour newColour) {
        this.colour = Objects.requireNonNull(newColour);
    }

    public void changeOccasions(Collection<Occasion> newOccasions) {
        this.occasions = names(newOccasions);
    }

    public void changeSeasons(Collection<Season> newSeasons) {
        this.seasons = names(newSeasons);
    }

    public void attachPhoto(String publicId, String url) {
        this.photoPublicId = Objects.requireNonNull(publicId);
        this.photoUrl = Objects.requireNonNull(url);
    }

    public void removePhoto() {
        this.photoPublicId = null;
        this.photoUrl = null;
    }

    /** FR-WARD-06: set by "Wear today", restored by its undo. */
    public void markWornOn(LocalDate date) {
        this.lastWornOn = date;
    }

    private static List<String> names(Collection<? extends Enum<?>> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("At least one value is required");
        }
        return values.stream().map(Enum::name).distinct().sorted().collect(Collectors.toCollection(ArrayList::new));
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getUserId() {
        return userId;
    }

    public Optional<String> getName() {
        return Optional.ofNullable(name);
    }

    public ClothingCategory getCategory() {
        return category;
    }

    /** Empty for categories without types and for items added before types existed. */
    public Optional<ClothingType> getClothingType() {
        return Optional.ofNullable(clothingType);
    }

    public ClothingColour getColour() {
        return colour;
    }

    public Set<Occasion> getOccasions() {
        Set<Occasion> result = EnumSet.noneOf(Occasion.class);
        occasions.forEach(value -> result.add(Occasion.valueOf(value)));
        return result;
    }

    public Set<Season> getSeasons() {
        Set<Season> result = EnumSet.noneOf(Season.class);
        seasons.forEach(value -> result.add(Season.valueOf(value)));
        return result;
    }

    public Optional<String> getPhotoPublicId() {
        return Optional.ofNullable(photoPublicId);
    }

    public Optional<String> getPhotoUrl() {
        return Optional.ofNullable(photoUrl);
    }

    public Optional<LocalDate> getLastWornOn() {
        return Optional.ofNullable(lastWornOn);
    }

    public Optional<String> getGarmentType() {
        return Optional.ofNullable(garmentType);
    }

    public Optional<Pattern> getPattern() {
        return Optional.ofNullable(pattern);
    }

    /** The stored warmth, or one derived from category and seasons for items added before it existed. */
    public Warmth getWarmth() {
        return warmth == null ? Garment.defaultWarmth(category, getSeasons()) : warmth;
    }

    public boolean isRainReady() {
        return rainReady;
    }

    public TagSource getTagSource() {
        return tagSource;
    }

    public boolean isNeedsReview() {
        return needsReview;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
