package com.homi.shopping.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.pantry.application.IngredientService;
import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.application.IngredientCategory;
import com.homi.pantry.application.Unit;
import com.homi.shopping.domain.ShoppingItem;
import com.homi.shopping.persistence.ShoppingItemRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Use cases behind the shopping list endpoints (API.md §8.8). */
@Service
@Transactional
public class ShoppingService {

    public static final int MAX_NAME_LENGTH = 60;

    private final ShoppingItemRepository shopping;
    private final ShoppingCommandService commands;
    private final PantryQueryService pantry;
    private final IngredientService ingredients;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    ShoppingService(ShoppingItemRepository shopping, ShoppingCommandService commands, PantryQueryService pantry,
            IngredientService ingredients, ApplicationEventPublisher events, Clock clock) {
        this.shopping = shopping;
        this.commands = commands;
        this.pantry = pantry;
        this.ingredients = ingredients;
        this.events = events;
        this.clock = clock;
    }

    /** {@code ShoppingItem} (API.md §7). {@code category} is {@code OTHER} for free-text items (FR-SHOP-02). */
    public record ShoppingItemView(UUID id, IngredientRef ingredient, String customName, BigDecimal quantity,
            Unit unit, IngredientCategory category, boolean bought, List<SourceView> sources, UUID addedByUserId,
            Instant createdAt) {

        public String displayName() {
            return ingredient != null ? ingredient.name() : customName;
        }
    }

    public record SourceView(ShoppingSource source, UUID mealPlanId, boolean isAutomatic) {
    }

    public record AddResult(ShoppingItemView item, boolean created) {
    }

    /**
     * One bought line confirmed on the Done shopping screen (J3). A free-text item goes into the pantry
     * only when {@code addToPantry} is set (API3); {@code category} is for the ingredient created for it.
     * Quantity is required for everything that goes into the pantry.
     */
    public record CompletedLine(UUID shoppingItemId, BigDecimal quantity, Unit unit, LocalDate expiryDate,
            boolean addToPantry, IngredientCategory category) {
    }

    /** Sorted by category, then name; bought items last (API.md §8.8). */
    @Transactional(readOnly = true)
    public List<ShoppingItemView> list(UUID householdId) {
        List<ShoppingItem> all = new ArrayList<>(shopping.findOpenWithSources(householdId));
        all.addAll(shopping.findByHouseholdIdAndBoughtTrue(householdId));
        return views(householdId, all).stream()
                .sorted(Comparator.comparing(ShoppingItemView::bought)
                        .thenComparing(ShoppingItemView::category)
                        .thenComparing(view -> view.displayName().toLowerCase(Locale.ROOT)))
                .toList();
    }

    /** {@code POST /shopping-items} (US-50). Merges into an open line for the same item (FR-SHOP-03). */
    public AddResult addManually(UUID householdId, UUID userId, UUID ingredientId, String customName,
            BigDecimal quantity, Unit unit) {
        if ((ingredientId == null) == (customName == null)) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Send either ingredientId or customName");
        }
        if ((quantity == null) != (unit == null) || (quantity != null && quantity.signum() <= 0)) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Quantity must be positive and have a unit");
        }
        if (ingredientId != null && pantry.ingredient(householdId, ingredientId).isEmpty()) {
            throw HomiException.notFound("Ingredient");
        }
        if (customName != null && (customName.isBlank() || customName.strip().length() > MAX_NAME_LENGTH)) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Name must be 1–60 characters");
        }
        ShoppingCommandService.AddOutcome outcome = commands.addOrMerge(householdId, userId,
                new ShoppingCommandService.AddRequest(ingredientId, customName == null ? null : customName.strip(),
                        quantity, unit, ShoppingSource.MANUAL, null, null));
        return new AddResult(view(householdId, find(householdId, outcome.shoppingItemId())),
                outcome.result() == ShoppingCommandService.AddOutcome.Result.CREATED);
    }

    /** {@code PATCH /shopping-items/{id}}: change the quantity and/or tick or untick. */
    public ShoppingItemView update(UUID householdId, UUID userId, UUID itemId, BigDecimal quantity, Unit unit,
            Boolean bought) {
        ShoppingItem item = find(householdId, itemId);
        if (quantity != null || unit != null) {
            if (quantity == null || unit == null || quantity.signum() <= 0) {
                throw new HomiException(ErrorCode.VALIDATION_FAILED, "Quantity must be positive and have a unit");
            }
            item.setQuantity(quantity, unit.name());
        }
        if (Boolean.TRUE.equals(bought) && !item.isBought()) {
            item.markBought(userId, clock.instant());
        } else if (Boolean.FALSE.equals(bought) && item.isBought()) {
            boolean openLineExists = item.getIngredientId() != null
                    ? shopping.findByHouseholdIdAndIngredientIdAndBoughtFalse(householdId, item.getIngredientId()).isPresent()
                    : shopping.findOpenByCustomName(householdId, item.getCustomName()).isPresent();
            if (openLineExists) {
                throw new HomiException(ErrorCode.DUPLICATE, "This item is already on the list");
            }
            item.markNotBought();
        }
        return view(householdId, item);
    }

    /** {@code DELETE /shopping-items/{id}}, with all its sources. */
    public void delete(UUID householdId, UUID itemId) {
        shopping.delete(find(householdId, itemId));
    }

    /** {@code GET /shopping/export} (FR-SHOP-05): unbought items grouped by category, one per line. */
    @Transactional(readOnly = true)
    public String exportAsText(UUID householdId) {
        Map<IngredientCategory, List<ShoppingItemView>> byCategory = list(householdId).stream()
                .filter(view -> !view.bought())
                .collect(Collectors.groupingBy(ShoppingItemView::category, LinkedHashMap::new, Collectors.toList()));
        StringBuilder text = new StringBuilder();
        byCategory.forEach((category, views) -> {
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append(categoryLabel(category)).append('\n');
            views.forEach(view -> {
                text.append("- ").append(view.displayName());
                if (view.quantity() != null) {
                    text.append(" (").append(view.quantity().stripTrailingZeros().toPlainString())
                            .append(' ').append(view.unit().name().toLowerCase(Locale.ROOT)).append(')');
                }
                text.append('\n');
            });
        });
        return text.toString();
    }

    /**
     * {@code POST /shopping/complete} (J3, FR-SHOP-04). Removes the confirmed bought lines and
     * publishes {@link ShoppingCompleted}; rule R9 adds the items to the pantry in the same
     * transaction. Free-text items are included only if the user chose to add them (API3).
     */
    public ShoppingCompleted completeShopping(UUID householdId, UUID userId, List<CompletedLine> lines,
            UUID actionBatchId) {
        if (lines.isEmpty() || lines.stream().map(CompletedLine::shoppingItemId).distinct().count() != lines.size()) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Send each bought item once");
        }
        List<ShoppingCompleted.Item> forPantry = new ArrayList<>();
        for (CompletedLine line : lines) {
            ShoppingItem item = find(householdId, Objects.requireNonNull(line.shoppingItemId()));
            if (!item.isBought()) {
                throw new HomiException(ErrorCode.INVALID_STATE, "Only ticked items can be completed");
            }
            if (item.getIngredientId() != null || line.addToPantry()) {
                if (line.quantity() == null || line.unit() == null || line.quantity().signum() <= 0) {
                    throw new HomiException(ErrorCode.VALIDATION_FAILED, "Quantity is required for pantry items");
                }
                UUID ingredientId = item.getIngredientId() != null ? item.getIngredientId()
                        : ingredients.findOrCreate(householdId, item.getCustomName(), line.category(), line.unit());
                forPantry.add(new ShoppingCompleted.Item(ingredientId, line.quantity(), line.unit(),
                        line.expiryDate()));
            }
            shopping.delete(item);
        }
        ShoppingCompleted completed = new ShoppingCompleted(householdId, userId, forPantry, actionBatchId);
        events.publishEvent(completed);
        return completed;
    }

    private ShoppingItem find(UUID householdId, UUID itemId) {
        return shopping.findByIdAndHouseholdId(itemId, householdId)
                .orElseThrow(() -> HomiException.notFound("Shopping item"));
    }

    private ShoppingItemView view(UUID householdId, ShoppingItem item) {
        return views(householdId, List.of(item)).getFirst();
    }

    private List<ShoppingItemView> views(UUID householdId, List<ShoppingItem> items) {
        Map<UUID, IngredientRef> refs = pantry.ingredients(householdId, items.stream()
                .map(ShoppingItem::getIngredientId).filter(Objects::nonNull).distinct().toList());
        return items.stream().map(item -> {
            IngredientRef ref = item.getIngredientId() == null ? null : refs.get(item.getIngredientId());
            return new ShoppingItemView(item.getId(), ref, item.getCustomName(), item.getQuantity(),
                    item.getUnit() == null ? null : Unit.valueOf(item.getUnit()),
                    ref == null ? IngredientCategory.OTHER : ref.category(), item.isBought(),
                    item.getSources().stream()
                            .map(source -> new SourceView(source.getSource(), source.getMealPlanId(),
                                    source.getSource() != ShoppingSource.MANUAL))
                            .toList(),
                    item.getAddedByUserId(), item.getCreatedAt());
        }).toList();
    }

    private static String categoryLabel(IngredientCategory category) {
        String words = category.name().replace("_PULSES", "_&_PULSES").replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}
