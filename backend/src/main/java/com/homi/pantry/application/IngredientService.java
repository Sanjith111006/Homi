package com.homi.pantry.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.domain.Ingredient;
import com.homi.pantry.domain.IngredientCategory;
import com.homi.pantry.domain.Unit;
import com.homi.pantry.persistence.IngredientRepository;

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

    /** Autocomplete over names and aliases, prefix matches; system and the household's own. */
    @Transactional(readOnly = true)
    public List<IngredientRef> search(UUID householdId, String q, int limit) {
        String prefix = Objects.requireNonNull(q).strip();
        if (prefix.isEmpty() || prefix.length() > MAX_NAME_LENGTH || limit < 1 || limit > MAX_LIMIT) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "q must be 1–60 characters and limit 1–10");
        }
        return ingredients.searchVisible(householdId, escapeLike(prefix), limit).stream()
                .map(DefaultPantryQueryService::toRef)
                .toList();
    }

    /**
     * Creates a custom ingredient ("Add 'X' as new item").
     *
     * @throws HomiException {@code DUPLICATE} with the existing ingredient in {@code current} when
     *         a system or own ingredient already has this name
     */
    public IngredientRef createCustom(UUID householdId, String name, IngredientCategory category, Unit canonicalUnit,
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
                    DefaultPantryQueryService.toRef(existing.getFirst()));
        }
        Ingredient created = Ingredient.custom(householdId, stripped,
                category == null ? IngredientCategory.OTHER : category, Objects.requireNonNull(canonicalUnit));
        if (defaultThreshold != null) {
            created.changeDefaultThreshold(defaultThreshold);
        }
        return DefaultPantryQueryService.toRef(ingredients.save(created));
    }

    /** Escapes LIKE wildcards so user input is matched literally (PostgreSQL's default escape is {@code \}). */
    static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
