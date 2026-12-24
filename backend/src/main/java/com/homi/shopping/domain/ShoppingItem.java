package com.homi.shopping.domain;

import com.homi.shopping.application.ShoppingSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.persistence.AssignedIdEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * One line on the household shopping list (FR-SHOP-01, FR-SHOP-03). Either a catalogue ingredient or a
 * free-text name. An open line is unique per ingredient or name, so new requests merge into it
 * and each contribution is kept as a {@link ShoppingItemSource}.
 */
@Entity
@Table(name = "shopping_items")
public class ShoppingItem extends AssignedIdEntity {

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "ingredient_id", updatable = false)
    private UUID ingredientId;

    @Column(name = "custom_name", updatable = false)
    private String customName;

    @Column(name = "quantity", precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit")
    private String unit;

    @Column(name = "added_by_user_id", updatable = false)
    private UUID addedByUserId;

    @Column(name = "bought", nullable = false)
    private boolean bought;

    @Column(name = "bought_at")
    private Instant boughtAt;

    @Column(name = "bought_by_user_id")
    private UUID boughtByUserId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "shoppingItem", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ShoppingItemSource> sources = new ArrayList<>();

    protected ShoppingItem() {
    }

    private ShoppingItem(UUID householdId, UUID ingredientId, String customName, BigDecimal quantity, String unit,
            UUID addedByUserId) {
        super(UUID.randomUUID());
        if ((quantity == null) != (unit == null)) {
            throw new IllegalArgumentException("Quantity and unit are given together");
        }
        if (quantity != null && quantity.signum() <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.householdId = Objects.requireNonNull(householdId);
        this.ingredientId = ingredientId;
        this.customName = customName;
        this.quantity = quantity;
        this.unit = unit;
        this.addedByUserId = addedByUserId;
    }

    public static ShoppingItem forIngredient(UUID householdId, UUID ingredientId, BigDecimal quantity, String unit,
            UUID addedByUserId) {
        return new ShoppingItem(householdId, Objects.requireNonNull(ingredientId), null, quantity, unit, addedByUserId);
    }

    public static ShoppingItem custom(UUID householdId, String name, BigDecimal quantity, String unit,
            UUID addedByUserId) {
        String stripped = Objects.requireNonNull(name).strip();
        if (stripped.isEmpty()) {
            throw new IllegalArgumentException("Name must not be blank");
        }
        return new ShoppingItem(householdId, null, stripped, quantity, unit, addedByUserId);
    }

    /** Records why this item is needed; the line quantity is the caller's merged total. */
    public ShoppingItemSource addSource(ShoppingSource source, UUID mealPlanId, String sourceKey, BigDecimal quantity) {
        ShoppingItemSource added = new ShoppingItemSource(this, source, mealPlanId, sourceKey, quantity);
        sources.add(added);
        return added;
    }

    public void removeSourcesForMealPlan(UUID mealPlanId) {
        sources.removeIf(source -> mealPlanId.equals(source.getMealPlanId()));
    }

    public void setQuantity(BigDecimal quantity, String unit) {
        if ((quantity == null) != (unit == null)) {
            throw new IllegalArgumentException("Quantity and unit are given together");
        }
        this.quantity = quantity;
        this.unit = unit;
    }

    public void markBought(UUID userId, Instant now) {
        this.bought = true;
        this.boughtAt = Objects.requireNonNull(now);
        this.boughtByUserId = userId;
    }

    public void markNotBought() {
        this.bought = false;
        this.boughtAt = null;
        this.boughtByUserId = null;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getIngredientId() {
        return ingredientId;
    }

    public String getCustomName() {
        return customName;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    /** Unit code, for example {@code G}, or null when no quantity is given. */
    public String getUnit() {
        return unit;
    }

    public UUID getAddedByUserId() {
        return addedByUserId;
    }

    public boolean isBought() {
        return bought;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getBoughtAt() {
        return boughtAt;
    }

    public UUID getBoughtByUserId() {
        return boughtByUserId;
    }

    public List<ShoppingItemSource> getSources() {
        return List.copyOf(sources);
    }
}
