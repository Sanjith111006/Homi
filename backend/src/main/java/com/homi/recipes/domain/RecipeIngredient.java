package com.homi.recipes.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/** One ingredient line of a recipe. The ingredient is referenced by ID only (ARCHITECTURE.md §3.3). */
@Entity
@Table(name = "recipe_ingredients")
public class RecipeIngredient {

    @EmbeddedId
    private Key key;

    @MapsId("recipeId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit", nullable = false)
    private String unit;

    @Column(name = "is_essential", nullable = false)
    private boolean isEssential;

    protected RecipeIngredient() {
    }

    RecipeIngredient(Recipe recipe, Recipe.Line line) {
        this.key = new Key(recipe.getId(), line.ingredientId());
        this.recipe = recipe;
        this.quantity = line.quantity();
        this.unit = line.unit();
        this.isEssential = line.isEssential();
    }

    void update(Recipe.Line line) {
        this.quantity = line.quantity();
        this.unit = line.unit();
        this.isEssential = line.isEssential();
    }

    public UUID getIngredientId() {
        return key.ingredientId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    /** Unit code, for example {@code G} or {@code PCS} (DATABASE.md §2.5). */
    public String getUnit() {
        return unit;
    }

    public boolean isEssential() {
        return isEssential;
    }

    @Embeddable
    public static class Key implements Serializable {

        @Column(name = "recipe_id", nullable = false)
        private UUID recipeId;

        @Column(name = "ingredient_id", nullable = false)
        private UUID ingredientId;

        protected Key() {
        }

        Key(UUID recipeId, UUID ingredientId) {
            this.recipeId = recipeId;
            this.ingredientId = ingredientId;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key
                    && java.util.Objects.equals(recipeId, key.recipeId)
                    && java.util.Objects.equals(ingredientId, key.ingredientId);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(recipeId, ingredientId);
        }
    }
}
