package com.homi.pantry.api;

import com.homi.pantry.application.Pages;
import com.homi.pantry.application.KitchenMembers;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionBatchRecorder.Trigger;
import com.homi.common.web.ActionResult;
import com.homi.common.web.PageResponse;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdTime;
import com.homi.pantry.api.PantryRequests.AddStockRequest;
import com.homi.pantry.api.PantryRequests.AdjustRequest;
import com.homi.pantry.api.PantryRequests.CreateIngredientRequest;
import com.homi.pantry.api.PantryRequests.UpdatePantryItemRequest;
import com.homi.pantry.application.PantryResponses.LogEntryResponse;
import com.homi.pantry.application.PantryResponses.PantryItemResponse;
import com.homi.pantry.application.IngredientService;
import com.homi.pantry.application.IngredientService.IngredientView;
import com.homi.pantry.application.PantryCommandService.AddStock;
import com.homi.pantry.application.PantryService;
import com.homi.pantry.application.PantryViews;
import com.homi.pantry.application.PantryViews.ListQuery;
import com.homi.pantry.application.PantryViews.PantryItemView;
import com.homi.pantry.application.IngredientCategory;
import com.homi.pantry.application.PantryChangeReason;
import com.homi.pantry.domain.PantryItemStatus;
import com.homi.pantry.domain.StorageLocation;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.6 Pantry. All endpoints are MEMBER-level. */
@RestController
@RequestMapping("/api/v1")
class PantryController {

    /** API.md §6.1: page size default 50, maximum 100. */
    static final int MAX_PAGE_SIZE = 100;

    private final PantryService pantry;
    private final IngredientService ingredients;
    private final HouseholdDirectory directory;
    private final HouseholdTime time;
    private final ActionBatchRecorder recorder;

    PantryController(PantryService pantry, IngredientService ingredients, HouseholdDirectory directory,
            HouseholdTime time, ActionBatchRecorder recorder) {
        this.pantry = pantry;
        this.ingredients = ingredients;
        this.directory = directory;
        this.time = time;
        this.recorder = recorder;
    }

    @GetMapping("/ingredients")
    List<IngredientView> searchIngredients(HouseholdContext context, @RequestParam String q,
            @RequestParam(defaultValue = "6") int limit) {
        return ingredients.search(context.requireHouseholdId(), q, limit);
    }

    @PostMapping("/ingredients")
    @ResponseStatus(HttpStatus.CREATED)
    IngredientView createIngredient(HouseholdContext context, @Valid @RequestBody CreateIngredientRequest request) {
        return ingredients.createCustom(context.requireHouseholdId(), request.name(), request.category(),
                request.canonicalUnit(), request.defaultThreshold());
    }

    @GetMapping("/pantry-items")
    PageResponse<PantryItemResponse> list(HouseholdContext context,
            @RequestParam(required = false) Set<PantryItemStatus> status,
            @RequestParam(required = false) Set<StorageLocation> location,
            @RequestParam(required = false) Set<IngredientCategory> category,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean includeHidden,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        UUID householdId = context.requireHouseholdId();
        ListQuery query = new ListQuery(status, location, category, q, includeHidden, sortOf(sort));
        List<PantryItemView> items = pantry.list(householdId, query, time.today(householdId));
        KitchenMembers members = KitchenMembers.of(directory, householdId);
        return Pages.of(items, page, size, MAX_PAGE_SIZE, view -> PantryItemResponse.from(view, members));
    }

    @PostMapping("/pantry-items")
    ResponseEntity<PantryItemResponse> addStock(HouseholdContext context,
            @Valid @RequestBody AddStockRequest request) {
        UUID householdId = context.requireHouseholdId();
        PantryViews.AddResult result = pantry.addStock(householdId, context.userId(),
                new AddStock(request.ingredientId(), request.quantity().amount(), request.quantity().unit(),
                        request.expiryDate(), PantryChangeReason.MANUAL, null, request.lowStockThreshold(),
                        request.storageLocation()),
                time.today(householdId));
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(response(householdId, result.item()));
    }

    @GetMapping("/pantry-items/{id}")
    PantryItemResponse get(HouseholdContext context, @PathVariable UUID id) {
        UUID householdId = context.requireHouseholdId();
        return response(householdId, pantry.get(householdId, id, time.today(householdId)));
    }

    @PatchMapping("/pantry-items/{id}")
    PantryItemResponse update(HouseholdContext context, @PathVariable UUID id,
            @Valid @RequestBody UpdatePantryItemRequest request) {
        UUID householdId = context.requireHouseholdId();
        LocalDate today = time.today(householdId);
        PantryItemView current = pantry.get(householdId, id, today);
        Optional<StorageLocation> location = request.storageLocation;
        return response(householdId, pantry.updateSettings(householdId, context.userId(), id,
                request.lowStockThreshold != null ? request.lowStockThreshold : current.lowStockThreshold(),
                location != null ? location.orElse(null) : current.storageLocation(), today));
    }

    @PostMapping("/pantry-items/{id}/adjust")
    ActionResult<PantryItemResponse> adjust(HouseholdContext context, @PathVariable UUID id,
            @Valid @RequestBody AdjustRequest request) {
        UUID householdId = context.requireHouseholdId();
        UUID actionBatchId = recorder.start(householdId, context.userId(), Trigger.PANTRY_ADJUSTED);
        PantryViews.AdjustResult result = pantry.adjust(householdId, context.userId(), id, request.delta(),
                Boolean.TRUE.equals(request.setToZero()), request.batchId(), actionBatchId,
                time.today(householdId));
        List<ActionResult.Warning> warnings = result.clamped()
                ? List.of(new ActionResult.Warning("UNIT_NEEDS_CHECK",
                        "That was more than you had, so this item is now at 0."))
                : List.of();
        return recorder.attach(new ActionResult<>(response(householdId, result.item()), null, List.of(), warnings));
    }

    @PostMapping("/pantry-batches/{id}/discard")
    ActionResult<PantryItemResponse> discard(HouseholdContext context, @PathVariable UUID id) {
        UUID householdId = context.requireHouseholdId();
        UUID actionBatchId = recorder.start(householdId, context.userId(), Trigger.PANTRY_ADJUSTED);
        return recorder.attach(ActionResult.of(response(householdId,
                pantry.discardBatch(householdId, context.userId(), id, actionBatchId, time.today(householdId)))));
    }

    @PostMapping("/pantry-batches/{id}/keep")
    PantryItemResponse keep(HouseholdContext context, @PathVariable UUID id) {
        UUID householdId = context.requireHouseholdId();
        return response(householdId, pantry.keepBatch(householdId, id, time.today(householdId)));
    }

    @DeleteMapping("/pantry-items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(HouseholdContext context, @PathVariable UUID id) {
        pantry.delete(context.requireHouseholdId(), id);
    }

    @GetMapping("/pantry-items/{id}/log")
    PageResponse<LogEntryResponse> log(HouseholdContext context, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        UUID householdId = context.requireHouseholdId();
        Pages.check(page, size, MAX_PAGE_SIZE);
        KitchenMembers members = KitchenMembers.of(directory, householdId);
        return PageResponse.of(pantry.log(householdId, id, PageRequest.of(page, size)),
                entry -> LogEntryResponse.from(entry, members));
    }

    private PantryItemResponse response(UUID householdId, PantryItemView view) {
        return PantryItemResponse.from(view, KitchenMembers.of(directory, householdId));
    }

    private static PantryViews.Sort sortOf(String sort) {
        return switch (sort) {
            case "name" -> PantryViews.Sort.NAME;
            case "expiry" -> PantryViews.Sort.EXPIRY;
            default -> throw ValidationException.ofField("sort", "INVALID_VALUE", "Use name or expiry.");
        };
    }
}
