package com.homi.recipes.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;

import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.application.PantryQueryService.IngredientStock;
import com.homi.pantry.application.Unit;
import com.homi.recipes.domain.AvailabilityState;
import com.homi.recipes.domain.IngredientLine;
import com.homi.recipes.domain.Recipe;
import com.homi.recipes.domain.RecipeIngredient;
import com.homi.recipes.domain.RecipeMatch;
import com.homi.recipes.domain.RecipeMatcher;
import com.homi.recipes.domain.ServingsScaler;
import com.homi.recipes.domain.Stock;

import org.springframework.stereotype.Component;

/**
 * Feeds the pure {@link RecipeMatcher} with the household's real stock and staples
 * (FR-COOK-03/04). Pantry stock is read once per unit for all recipes together, so a ranked list
 * costs a handful of queries, not one per recipe.
 */
@Component
class RecipeMatching {

    private final PantryQueryService pantry;
    private final HouseholdStaples staples;

    RecipeMatching(PantryQueryService pantry, HouseholdStaples staples) {
        this.pantry = pantry;
        this.staples = staples;
    }

    /** One recipe line prepared for display and deduction, in the recipe line's unit. */
    record Line(IngredientRef ingredient, BigDecimal needed, Unit unit, boolean isEssential, AvailabilityState state,
            IngredientStock stock) {

        /** What the household has, in the recipe line's unit, when it can be expressed in it. */
        BigDecimal have() {
            return stock != null && stock.state() == PantryQueryService.StockState.AVAILABLE ? stock.amount() : null;
        }
    }

    record Evaluated(Recipe recipe, int servings, RecipeMatch match, List<Line> lines) {
    }

    Evaluated evaluate(UUID householdId, Recipe recipe, int servings, LocalDate today) {
        return evaluateAll(householdId, List.of(recipe), ignored -> servings, today).getFirst();
    }

    List<Evaluated> evaluateAll(UUID householdId, Collection<Recipe> recipes, ToIntFunction<Recipe> servingsFor,
            LocalDate today) {
        Set<UUID> stapleIds = staples.stapleIngredientIds(householdId);
        Map<Unit, Map<UUID, Unit>> requestsByUnit = new EnumMap<>(Unit.class);
        Set<UUID> allIngredients = new java.util.HashSet<>();
        for (Recipe recipe : recipes) {
            for (RecipeIngredient ingredient : recipe.getIngredients()) {
                allIngredients.add(ingredient.getIngredientId());
                if (!stapleIds.contains(ingredient.getIngredientId())) {
                    Unit unit = Unit.valueOf(ingredient.getUnit());
                    requestsByUnit.computeIfAbsent(unit, ignored -> new HashMap<>())
                            .put(ingredient.getIngredientId(), unit);
                }
            }
        }
        Map<Unit, Map<UUID, IngredientStock>> stockByUnit = new EnumMap<>(Unit.class);
        requestsByUnit.forEach((unit, requests) -> stockByUnit.put(unit, pantry.stockFor(householdId, requests, today)));
        Map<UUID, IngredientRef> refs = pantry.ingredients(householdId, allIngredients);

        List<Evaluated> evaluated = new ArrayList<>(recipes.size());
        for (Recipe recipe : recipes) {
            int servings = servingsFor.applyAsInt(recipe);
            List<IngredientLine> matcherLines = new ArrayList<>();
            List<IngredientStock> stocks = new ArrayList<>();
            for (RecipeIngredient ingredient : recipe.getIngredients()) {
                UUID id = ingredient.getIngredientId();
                Unit unit = Unit.valueOf(ingredient.getUnit());
                BigDecimal needed = ServingsScaler.scale(ingredient.getQuantity(), recipe.getServings(), servings);
                IngredientStock stock = stapleIds.contains(id) ? null : stockByUnit.get(unit).get(id);
                matcherLines.add(new IngredientLine(id, nameOf(refs, id), needed, ingredient.isEssential(),
                        toMatcherStock(stock), stock != null && stock.isExpiringSoon()));
                stocks.add(stock);
            }
            RecipeMatch match = RecipeMatcher.match(matcherLines);
            List<Line> lines = new ArrayList<>(matcherLines.size());
            for (int i = 0; i < matcherLines.size(); i++) {
                IngredientLine line = matcherLines.get(i);
                RecipeIngredient ingredient = recipe.getIngredients().get(i);
                lines.add(new Line(refs.get(line.ingredientId()), line.needed(), Unit.valueOf(ingredient.getUnit()),
                        line.isEssential(), match.availability().get(i).state(), stocks.get(i)));
            }
            evaluated.add(new Evaluated(recipe, servings, match, lines));
        }
        return evaluated;
    }

    private static Stock toMatcherStock(IngredientStock stock) {
        if (stock == null) {
            return Stock.staple();
        }
        return switch (stock.state()) {
            case AVAILABLE -> Stock.of(stock.amount());
            case UNIT_MISMATCH -> Stock.unitMismatch();
            case NOT_IN_PANTRY -> Stock.none();
        };
    }

    private static String nameOf(Map<UUID, IngredientRef> refs, UUID id) {
        IngredientRef ref = refs.get(id);
        return ref == null ? "Unknown ingredient" : ref.name();
    }
}
