package com.homi.shopping.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.homi.common.security.HouseholdContext;
import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionBatchRecorder.Trigger;
import com.homi.common.web.ActionResult;
import com.homi.common.web.IdempotentRequests;
import com.homi.common.web.UserRef;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdTime;
import com.homi.pantry.application.KitchenMembers;
import com.homi.pantry.application.PantryResponses.PantryItemResponse;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.application.PantryService;
import com.homi.pantry.application.IngredientCategory;
import com.homi.pantry.application.Unit;
import com.homi.recipes.application.RecipeQueryService;
import com.homi.shopping.application.ShoppingCompleted;
import com.homi.shopping.application.ShoppingService;
import com.homi.shopping.application.ShoppingService.CompletedLine;
import com.homi.shopping.application.ShoppingService.ShoppingItemView;
import com.homi.shopping.application.ShoppingSource;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.8 Shopping list. All endpoints are MEMBER-level; Done shopping is idempotent (IK). */
@RestController
@RequestMapping("/api/v1")
class ShoppingController {

    private final ShoppingService shopping;
    private final PantryService pantry;
    private final RecipeQueryService recipes;
    private final HouseholdDirectory directory;
    private final HouseholdTime time;
    private final IdempotentRequests idempotentRequests;
    private final ActionBatchRecorder recorder;

    ShoppingController(ShoppingService shopping, PantryService pantry, RecipeQueryService recipes,
            HouseholdDirectory directory, HouseholdTime time, IdempotentRequests idempotentRequests,
            ActionBatchRecorder recorder) {
        this.shopping = shopping;
        this.pantry = pantry;
        this.recipes = recipes;
        this.directory = directory;
        this.time = time;
        this.idempotentRequests = idempotentRequests;
        this.recorder = recorder;
    }

    record QuantityDto(@NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal amount, @NotNull Unit unit) {
    }

    /** Exactly one of {@code ingredientId} and {@code customName} (checked by the service). */
    record AddItemRequest(UUID ingredientId, @Size(min = 1, max = 60) String customName,
            @Valid QuantityDto quantity) {
    }

    record UpdateItemRequest(@Valid QuantityDto quantity, Boolean bought) {
    }

    /** {@code addToPantry} and {@code category} matter only for free-text items (API3). */
    record CompletedItemRequest(@NotNull UUID shoppingItemId, @Valid QuantityDto quantity,
            @Nullable LocalDate expiryDate, Boolean addToPantry, IngredientCategory category) {
    }

    record CompleteRequest(@NotEmpty @Size(max = 200) List<@NotNull @Valid CompletedItemRequest> items) {
    }

    record Quantity(BigDecimal amount, Unit unit) {
    }

    @Schema(name = "ShoppingItemSource")
    record SourceResponse(ShoppingSource source, @Nullable UUID mealPlanId, @Nullable String recipeName, boolean isAutomatic) {
    }

    /** API.md §7.6 {@code ShoppingItem}. */
    @Schema(name = "ShoppingItem")
    record ShoppingItemResponse(UUID id, @Nullable IngredientRef ingredient, @Nullable String customName,
            @Nullable Quantity quantity, IngredientCategory category, boolean bought, List<SourceResponse> sources, @Nullable UserRef addedBy,
            Instant createdAt) {
    }

    @GetMapping("/shopping-items")
    List<ShoppingItemResponse> list(HouseholdContext context) {
        UUID householdId = context.requireHouseholdId();
        return responses(householdId, shopping.list(householdId));
    }

    @PostMapping("/shopping-items")
    ResponseEntity<ShoppingItemResponse> add(HouseholdContext context, @Valid @RequestBody AddItemRequest request) {
        UUID householdId = context.requireHouseholdId();
        ShoppingService.AddResult result = shopping.addManually(householdId, context.userId(), request.ingredientId(),
                request.customName(), request.quantity() == null ? null : request.quantity().amount(),
                request.quantity() == null ? null : request.quantity().unit());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(responses(householdId, List.of(result.item())).getFirst());
    }

    @PatchMapping("/shopping-items/{id}")
    ShoppingItemResponse update(HouseholdContext context, @PathVariable UUID id,
            @Valid @RequestBody UpdateItemRequest request) {
        UUID householdId = context.requireHouseholdId();
        ShoppingItemView updated = shopping.update(householdId, context.userId(), id,
                request.quantity() == null ? null : request.quantity().amount(),
                request.quantity() == null ? null : request.quantity().unit(), request.bought());
        return responses(householdId, List.of(updated)).getFirst();
    }

    @DeleteMapping("/shopping-items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(HouseholdContext context, @PathVariable UUID id) {
        shopping.delete(context.requireHouseholdId(), id);
    }

    /**
     * Done shopping. The pantry items are added by rule R9 in the same transaction; the response
     * returns the current pantry items for everything that was added.
     */
    @PostMapping("/shopping/complete")
    ResponseEntity<ActionResult<List<PantryItemResponse>>> complete(HouseholdContext context,
            HttpServletRequest http, @Valid @RequestBody CompleteRequest request) {
        UUID householdId = context.requireHouseholdId();
        List<CompletedLine> lines = request.items().stream()
                .map(item -> new CompletedLine(item.shoppingItemId(),
                        item.quantity() == null ? null : item.quantity().amount(),
                        item.quantity() == null ? null : item.quantity().unit(), item.expiryDate(),
                        Boolean.TRUE.equals(item.addToPantry()), item.category()))
                .toList();
        return typed(idempotentRequests.execute(context, http, () -> {
            UUID batchId = recorder.start(householdId, context.userId(), Trigger.SHOPPING_COMPLETED);
            ShoppingCompleted completed = shopping.completeShopping(householdId, context.userId(), lines, batchId);
            Set<UUID> ingredientIds = completed.items().stream()
                    .map(ShoppingCompleted.Item::ingredientId)
                    .collect(Collectors.toSet());
            KitchenMembers members = KitchenMembers.of(directory, householdId);
            List<PantryItemResponse> items = pantry.itemsForIngredients(householdId, ingredientIds,
                    time.today(householdId)).stream()
                    .map(view -> PantryItemResponse.from(view, members))
                    .toList();
            return ResponseEntity.ok(recorder.attach(ActionResult.of(items)));
        }));
    }

    @GetMapping(value = "/shopping/export", produces = MediaType.TEXT_PLAIN_VALUE)
    String export(HouseholdContext context) {
        return shopping.exportAsText(context.requireHouseholdId());
    }

    /** A replayed response is the same JSON, read back as a tree, so only the declared type differs. */
    @SuppressWarnings("unchecked")
    private static <T> ResponseEntity<ActionResult<T>> typed(ResponseEntity<?> response) {
        return (ResponseEntity<ActionResult<T>>) response;
    }

    private List<ShoppingItemResponse> responses(UUID householdId, List<ShoppingItemView> views) {
        KitchenMembers members = KitchenMembers.of(directory, householdId);
        Set<UUID> mealPlanIds = views.stream()
                .flatMap(view -> view.sources().stream())
                .map(ShoppingService.SourceView::mealPlanId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, String> recipeNames = recipes.mealPlanNames(householdId, mealPlanIds);
        return views.stream()
                .map(view -> new ShoppingItemResponse(view.id(), view.ingredient(), view.customName(),
                        view.quantity() == null || view.unit() == null ? null
                                : new Quantity(view.quantity(), view.unit()),
                        view.category(), view.bought(),
                        view.sources().stream()
                                .map(source -> new SourceResponse(source.source(), source.mealPlanId(),
                                        source.mealPlanId() == null ? null : recipeNames.get(source.mealPlanId()),
                                        source.isAutomatic()))
                                .toList(),
                        members.ref(view.addedByUserId()), view.createdAt()))
                .toList();
    }
}
