package com.homi.recipes.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import com.homi.common.web.UserRef;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.application.Unit;
import com.homi.recipes.application.RecipeViews.AvailabilityLine;
import com.homi.recipes.application.RecipeViews.DeductionLine;
import com.homi.recipes.application.RecipeViews.DeductionPreview;
import com.homi.recipes.application.RecipeViews.MealPlanView;
import com.homi.recipes.application.RecipeViews.RecipeCard;
import com.homi.recipes.application.RecipeViews.RecipeDetail;
import com.homi.recipes.application.RecipeViews.RecipeLine;
import com.homi.recipes.domain.AvailabilityState;
import com.homi.recipes.domain.Cuisine;
import com.homi.recipes.domain.Diet;
import com.homi.recipes.domain.Difficulty;
import com.homi.recipes.domain.MealPlanStatus;
import com.homi.recipes.application.MealType;

import java.util.function.Function;

/** Response bodies of API.md §7.6. */
final class RecipeResponses {

    private RecipeResponses() {
    }

    record Quantity(BigDecimal amount, Unit unit) {

        static Quantity of(BigDecimal amount, Unit unit) {
            return amount == null || unit == null ? null : new Quantity(amount, unit);
        }
    }

    record RecipeCardResponse(UUID id, String name, Cuisine cuisine, Diet diet, List<MealType> mealTypes,
            int prepMinutes, Difficulty difficulty, String imageUrl, boolean isCustom, boolean isFavourite,
            int matchScore, List<String> missingEssential, boolean usesExpiringItems, int availableCount,
            int requiredCount) {

        static RecipeCardResponse from(RecipeCard card) {
            return new RecipeCardResponse(card.id(), card.name(), card.cuisine(), card.diet(), card.mealTypes(),
                    card.prepMinutes(), card.difficulty(), card.imageUrl(), card.isCustom(), card.isFavourite(),
                    card.matchScore(), card.missingEssential(), card.usesExpiringItems(), card.availableCount(),
                    card.requiredCount());
        }
    }

    record RecipeIngredientResponse(IngredientRef ingredient, BigDecimal quantity, Unit unit, boolean isEssential) {

        static RecipeIngredientResponse from(RecipeLine line) {
            return new RecipeIngredientResponse(line.ingredient(), line.quantity(), line.unit(), line.isEssential());
        }
    }

    record AvailabilityResponse(IngredientRef ingredient, Quantity needed, Quantity have, AvailabilityState state,
            boolean isEssential) {

        static AvailabilityResponse from(AvailabilityLine line) {
            return new AvailabilityResponse(line.ingredient(), Quantity.of(line.needed(), line.unit()),
                    Quantity.of(line.have(), line.unit()), line.state(), line.isEssential());
        }
    }

    /** API.md §7.6 {@code Recipe}: every {@code RecipeCard} field plus the detail. */
    record RecipeResponse(UUID id, String name, Cuisine cuisine, Diet diet, List<MealType> mealTypes,
            int prepMinutes, Difficulty difficulty, String imageUrl, boolean isCustom, boolean isFavourite,
            int matchScore, List<String> missingEssential, boolean usesExpiringItems, int availableCount,
            int requiredCount, String description, int servings, List<String> steps,
            List<RecipeIngredientResponse> ingredients, List<AvailabilityResponse> availability, UserRef createdBy,
            boolean canEdit, int version) {

        static RecipeResponse from(RecipeDetail detail, Function<UUID, UserRef> members) {
            RecipeCard card = detail.card();
            return new RecipeResponse(card.id(), card.name(), card.cuisine(), card.diet(), card.mealTypes(),
                    card.prepMinutes(), card.difficulty(), card.imageUrl(), card.isCustom(), card.isFavourite(),
                    card.matchScore(), card.missingEssential(), card.usesExpiringItems(), card.availableCount(),
                    card.requiredCount(), detail.description(), detail.baseServings(), detail.steps(),
                    detail.ingredients().stream().map(RecipeIngredientResponse::from).toList(),
                    detail.availability().stream().map(AvailabilityResponse::from).toList(),
                    card.isCustom() ? members.apply(detail.createdByUserId()) : null, detail.canEdit(),
                    detail.version());
        }
    }

    /**
     * API.md §7.6 {@code MealPlan}. {@code cookingTaskId} is the task rule R3 created, for the member
     * who owns it; null for everyone else, because personal tasks are private (ADR 0016).
     */
    record MealPlanResponse(UUID id, UUID recipeId, String recipeName, LocalDate plannedDate, LocalTime plannedTime,
            int servings, MealPlanStatus status, UUID cookingTaskId, UserRef createdBy, Instant cookedAt) {

        static MealPlanResponse from(MealPlanView view, UUID cookingTaskId, Function<UUID, UserRef> members) {
            return new MealPlanResponse(view.id(), view.recipeId(), view.recipeName(), view.plannedDate(),
                    view.plannedTime(), view.servings(), view.status(), cookingTaskId,
                    members.apply(view.createdByUserId()), view.cookedAt());
        }
    }

    record DeductionLineResponse(UUID pantryItemId, IngredientRef ingredient, Quantity deduct, Quantity currentlyHave,
            Quantity remainingAfter, AvailabilityState state) {

        static DeductionLineResponse from(DeductionLine line) {
            return new DeductionLineResponse(line.pantryItemId(), line.ingredient(),
                    Quantity.of(line.deduct(), line.deductUnit()), Quantity.of(line.currentlyHave(), line.pantryUnit()),
                    Quantity.of(line.remainingAfter(), line.pantryUnit()), line.state());
        }
    }

    record DeductionPreviewResponse(UUID mealPlanId, List<DeductionLineResponse> lines) {

        static DeductionPreviewResponse from(DeductionPreview preview) {
            return new DeductionPreviewResponse(preview.mealPlanId(),
                    preview.lines().stream().map(DeductionLineResponse::from).toList());
        }
    }
}
