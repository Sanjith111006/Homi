package com.homi.wardrobe.domain;

import com.homi.common.persistence.AssignedIdEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * DATABASE.md §4.8 {@code outfits} with {@code outfit_items}: a combination the user saved or
 * wore. Suggestions that are only looked at are never stored.
 */
@Entity
@Table(name = "outfits")
@EntityListeners(AuditingEntityListener.class)
public class Outfit extends AssignedIdEntity {

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Occasion occasion;

    @Column(nullable = false)
    private boolean saved;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "outfit_items", joinColumns = @JoinColumn(name = "outfit_id"))
    @Column(name = "clothing_item_id", nullable = false)
    private Set<UUID> itemIds = new HashSet<>();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Outfit() {
    }

    public Outfit(UUID householdId, UUID userId, Occasion occasion, Collection<UUID> itemIds) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.userId = Objects.requireNonNull(userId);
        this.occasion = Objects.requireNonNull(occasion);
        this.itemIds = new HashSet<>(itemIds);
    }

    public void save() {
        this.saved = true;
    }

    public void unsave() {
        this.saved = false;
    }

    /** A deleted clothing item leaves the outfits it was in. */
    public void removeItem(UUID itemId) {
        itemIds.remove(itemId);
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getUserId() {
        return userId;
    }

    public Occasion getOccasion() {
        return occasion;
    }

    public boolean isSaved() {
        return saved;
    }

    public Set<UUID> getItemIds() {
        return Set.copyOf(itemIds);
    }

    public boolean hasSameItems(Collection<UUID> ids) {
        return itemIds.equals(new HashSet<>(ids));
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
