package com.homi.pantry.domain;

import com.homi.pantry.application.IngredientCategory;
import com.homi.pantry.application.Unit;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.persistence.AssignedIdEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 * A catalogue ingredient (FR-PAN-02). System ingredients are seeded ({@code seedKey} set,
 * {@code householdId} null); custom ingredients belong to one household.
 */
@Entity
@Table(name = "ingredients")
public class Ingredient extends AssignedIdEntity {

    @Column(name = "household_id", updatable = false)
    private UUID householdId;

    @Column(name = "seed_key", updatable = false)
    private String seedKey;

    @Column(name = "name", nullable = false)
    private String name;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "aliases", nullable = false)
    private List<String> aliases = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private IngredientCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "canonical_unit", nullable = false)
    private Unit canonicalUnit;

    @Column(name = "default_threshold", nullable = false, precision = 12, scale = 3)
    private BigDecimal defaultThreshold;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Ingredient() {
    }

    private Ingredient(UUID householdId, String name, IngredientCategory category, Unit canonicalUnit,
            BigDecimal defaultThreshold) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.name = Objects.requireNonNull(name).strip();
        this.category = Objects.requireNonNull(category);
        this.canonicalUnit = Objects.requireNonNull(canonicalUnit);
        this.defaultThreshold = Objects.requireNonNull(defaultThreshold);
    }

    /** A household's own ingredient, created when a pantry item names something not in the catalogue. */
    public static Ingredient custom(UUID householdId, String name, IngredientCategory category, Unit canonicalUnit) {
        return new Ingredient(householdId, name, category, canonicalUnit, BigDecimal.ZERO);
    }

    public void changeDefaultThreshold(BigDecimal defaultThreshold) {
        if (isSystem()) {
            throw new IllegalStateException("System ingredients are read-only");
        }
        if (Objects.requireNonNull(defaultThreshold).signum() < 0) {
            throw new IllegalArgumentException("Default threshold must not be negative");
        }
        this.defaultThreshold = defaultThreshold;
    }

    public boolean isSystem() {
        return householdId == null;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public String getSeedKey() {
        return seedKey;
    }

    public String getName() {
        return name;
    }

    public List<String> getAliases() {
        return List.copyOf(aliases);
    }

    public IngredientCategory getCategory() {
        return category;
    }

    public Unit getCanonicalUnit() {
        return canonicalUnit;
    }

    public BigDecimal getDefaultThreshold() {
        return defaultThreshold;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
