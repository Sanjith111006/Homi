package com.homi.household.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.household.application.IngredientCatalog;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** API.md §7.1 {@code IngredientRef}, as returned by the pantry-staples endpoints. */
@Schema(name = "StapleIngredient")
public record StapleResponse(UUID id, String name, String category, String canonicalUnit,
                             @JsonProperty("isCustom") boolean isCustom) {

    static StapleResponse from(IngredientCatalog.Ingredient ingredient) {
        return new StapleResponse(ingredient.id(), ingredient.name(), ingredient.category(),
                ingredient.canonicalUnit(), ingredient.isCustom());
    }
}
