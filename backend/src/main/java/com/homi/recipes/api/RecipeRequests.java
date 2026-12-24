package com.homi.recipes.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import com.homi.pantry.application.Unit;
import com.homi.recipes.application.RecipeViews.ConfirmedDeduction;
import com.homi.recipes.application.RecipeViews.IngredientInput;
import com.homi.recipes.domain.Cuisine;
import com.homi.recipes.domain.Diet;
import com.homi.recipes.domain.Difficulty;
import com.homi.recipes.application.MealType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Request bodies of API.md §8.7. Field limits follow API.md §7.6 and DATABASE.md §4.6. */
final class RecipeRequests {

    private RecipeRequests() {
    }

    record QuantityDto(@NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal amount, @NotNull Unit unit) {
    }

    record RecipeIngredientDto(@NotNull UUID ingredientId, @NotNull @Positive @Digits(integer = 9, fraction = 3)
            BigDecimal quantity, @NotNull Unit unit, boolean isEssential) {

        IngredientInput toInput() {
            return new IngredientInput(ingredientId, quantity, unit, isEssential);
        }
    }

    record CreateRecipeRequest(@NotBlank @Size(max = 100) String name, @Size(max = 500) String description,
            @NotNull Cuisine cuisine, @NotNull Diet diet, @NotEmpty List<@NotNull MealType> mealTypes,
            @NotNull @Min(1) @Max(600) Integer prepMinutes, @NotNull Difficulty difficulty,
            @NotNull @Min(1) @Max(20) Integer servings,
            @NotEmpty @Size(max = 30) List<@NotBlank @Size(max = 1000) String> steps,
            @NotEmpty @Size(max = 40) List<@NotNull @Valid RecipeIngredientDto> ingredients) {
    }

    /** Absent fields keep their current value; {@code version} is required (API.md §2.6). */
    record UpdateRecipeRequest(@NotNull Integer version, @Size(min = 1, max = 100) String name,
            @Size(max = 500) String description, Cuisine cuisine, Diet diet,
            @Size(min = 1) List<@NotNull MealType> mealTypes, @Min(1) @Max(600) Integer prepMinutes,
            Difficulty difficulty, @Min(1) @Max(20) Integer servings,
            @Size(min = 1, max = 30) List<@NotBlank @Size(max = 1000) String> steps,
            @Size(min = 1, max = 40) List<@NotNull @Valid RecipeIngredientDto> ingredients) {
    }

    record CookRequest(@NotNull LocalDate plannedDate, @NotNull LocalTime plannedTime,
            @NotNull @Min(1) @Max(20) Integer servings) {
    }

    record DeductionDto(@NotNull UUID ingredientId, @NotNull @Valid QuantityDto quantity) {

        ConfirmedDeduction toDeduction() {
            return new ConfirmedDeduction(ingredientId, quantity.amount(), quantity.unit());
        }
    }

    /** An empty list is "Skip": the meal is marked cooked without changing the pantry. */
    record CookConfirmationRequest(@NotNull @Size(max = 40) List<@NotNull @Valid DeductionDto> deductions) {
    }
}
