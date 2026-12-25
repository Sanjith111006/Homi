package com.homi.pantry.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.pantry.application.IngredientCategory;
import com.homi.pantry.domain.StorageLocation;
import com.homi.pantry.application.Unit;

import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Request bodies of API.md §8.6. */
final class PantryRequests {

    private PantryRequests() {
    }

    /** API.md §7.1 {@code Quantity}: amount above 0 with at most 3 decimals, and a unit. */
    record QuantityDto(@NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal amount, @NotNull Unit unit) {
    }

    record CreateIngredientRequest(@NotBlank @Size(max = 60) String name, IngredientCategory category,
            @NotNull Unit canonicalUnit, @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal defaultThreshold) {
    }

    record AddStockRequest(@NotNull UUID ingredientId, @NotNull @Valid QuantityDto quantity,
            @Nullable LocalDate expiryDate,
            @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal lowStockThreshold,
            @Nullable StorageLocation storageLocation) {
    }

    /**
     * Field-based so an absent field keeps its value while JSON {@code null} clears
     * {@code storageLocation} ({@code Optional.empty()}).
     */
    static class UpdatePantryItemRequest {

        @JsonProperty
        @DecimalMin("0")
        @Digits(integer = 9, fraction = 3)
        BigDecimal lowStockThreshold;

        @JsonProperty
        Optional<StorageLocation> storageLocation;
    }

    record AdjustRequest(@Digits(integer = 9, fraction = 3) BigDecimal delta, Boolean setToZero, UUID batchId) {
    }
}
