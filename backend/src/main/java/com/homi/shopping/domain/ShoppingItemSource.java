package com.homi.shopping.domain;

import com.homi.shopping.application.ShoppingSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.persistence.AssignedIdEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;

/**
 * One reason a shopping item is needed. {@code sourceKey} makes rule-created contributions
 * idempotent (API.md §9.1); a recipe contribution names its meal plan so cancelling the plan can
 * remove it.
 */
@Entity
@Table(name = "shopping_item_sources")
public class ShoppingItemSource extends AssignedIdEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shopping_item_id", nullable = false, updatable = false)
    private ShoppingItem shoppingItem;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, updatable = false)
    private ShoppingSource source;

    @Column(name = "meal_plan_id", updatable = false)
    private UUID mealPlanId;

    @Column(name = "source_key", updatable = false)
    private String sourceKey;

    @Column(name = "quantity", updatable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ShoppingItemSource() {
    }

    ShoppingItemSource(ShoppingItem shoppingItem, ShoppingSource source, UUID mealPlanId, String sourceKey,
            BigDecimal quantity) {
        super(UUID.randomUUID());
        if ((source == ShoppingSource.RECIPE) != (mealPlanId != null)) {
            throw new IllegalArgumentException("A meal plan is given exactly for recipe contributions");
        }
        if (quantity != null && quantity.signum() <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.shoppingItem = Objects.requireNonNull(shoppingItem);
        this.source = Objects.requireNonNull(source);
        this.mealPlanId = mealPlanId;
        this.sourceKey = sourceKey;
        this.quantity = quantity;
    }

    public ShoppingSource getSource() {
        return source;
    }

    public UUID getMealPlanId() {
        return mealPlanId;
    }

    public String getSourceKey() {
        return sourceKey;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
