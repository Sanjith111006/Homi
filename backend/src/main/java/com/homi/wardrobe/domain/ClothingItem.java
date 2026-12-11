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

    public void rename(String newName) {
        this.name = newName;
    }

    public void changeCategory(ClothingCategory newCategory) {
        this.category = Objects.requireNonNull(newCategory);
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
