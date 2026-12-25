package com.homi.pantry.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.domain.Ingredient;
import com.homi.pantry.persistence.IngredientRepository;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** {@code GET/POST /ingredients} (FR-PAN-02, API.md §8.6). */
@Service
@Transactional
public class IngredientService {

    public static final int MAX_NAME_LENGTH = 60;
    public static final int MAX_LIMIT = 10;

    private final IngredientRepository ingredients;

    IngredientService(IngredientRepository ingredients) {
        this.ingredients = ingredients;
    }

    /** {@code Ingredient} (API.md §7.5). */
    @Schema(name = "Ingredient")
    public record IngredientView(UUID id, String name, List<String> aliases, IngredientCategory category,
            Unit canonicalUnit, @Nullable BigDecimal defaultThreshold, boolean isCustom) {

        static IngredientView of(Ingredient ingredient) {
            return new IngredientView(ingredient.getId(), ingredient.getName(), ingredient.getAliases() == null ? List.of() : List.copyOf(ingredient.getAliases()),
                    ingredient.getCategory(), ingredient.getCanonicalUnit(), ingredient.getDefaultThreshold(),
                    !ingredient.isSystem());
        }
    }

    /** Autocomplete over names and aliases, prefix matches; system and the household's own. */
    @Transactional(readOnly = true)
    public List<IngredientView> search(UUID householdId, String q, int limit) {
        String prefix = Objects.requireNonNull(q).strip();
        if (prefix.isEmpty() || prefix.length() > MAX_NAME_LENGTH || limit < 1 || limit > MAX_LIMIT) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "q must be 1–60 characters and limit 1–10");
        }
        return ingredients.searchVisible(householdId, escapeLike(prefix), limit).stream()
                .map(IngredientView::of)
                .toList();
    }

    /**
     * Creates a custom ingredient ("Add 'X' as new item").
     *
     * @throws HomiException {@code DUPLICATE} with the existing ingredient in {@code current} when
     *         a system or own ingredient already has this name
     */
    public IngredientView createCustom(UUID householdId, String name, IngredientCategory category, Unit canonicalUnit,
            BigDecimal defaultThreshold) {
        String stripped = Objects.requireNonNull(name).strip();
        if (stripped.isEmpty() || stripped.length() > MAX_NAME_LENGTH) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Name must be 1–60 characters");
        }
        if (defaultThreshold != null && defaultThreshold.signum() < 0) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Default threshold must be zero or more");
        }
        List<Ingredient> existing = ingredients.findVisibleByName(householdId, stripped);
        if (!existing.isEmpty()) {
            throw new HomiException(ErrorCode.DUPLICATE, "An ingredient with this name already exists",
                    IngredientView.of(existing.getFirst()));
        }
        Ingredient created = Ingredient.custom(householdId, stripped,
                category == null ? IngredientCategory.OTHER : category, Objects.requireNonNull(canonicalUnit));
        if (defaultThreshold != null) {
            created.changeDefaultThreshold(defaultThreshold);
        }
        return IngredientView.of(ingredients.save(created));
    }

    /**
     * The visible ingredient with this name, or a new custom one. Used when a hand-typed shopping item
     * goes into the pantry (API3), where an existing name is a match, not an error.
     */
    public UUID findOrCreate(UUID householdId, String name, IngredientCategory category, Unit unit) {
        List<Ingredient> existing = ingredients.findVisibleByName(householdId, name.strip());
        return existing.isEmpty() ? createCustom(householdId, name, category, unit, null).id()
                : existing.getFirst().getId();
    }

    /** Escapes LIKE wildcards so user input is matched literally (PostgreSQL's default escape is {@code \}). */
    static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
