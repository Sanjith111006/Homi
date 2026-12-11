package com.homi.intelligence.application;

import com.homi.homecare.application.ChoreQueryService;
import com.homi.homecare.application.ChoreQueryService.ChoreSummary;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.domain.WhatsNextPlanner;
import com.homi.intelligence.domain.WhatsNextPlanner.Due;
import com.homi.intelligence.domain.WhatsNextPlanner.Expiring;
import com.homi.intelligence.domain.WhatsNextPlanner.Inputs;
import com.homi.intelligence.domain.WhatsNextPlanner.Item;
import com.homi.intelligence.domain.WhatsNextPlanner.Kind;
import com.homi.intelligence.domain.WhatsNextPlanner.Step;
import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.application.PantryQueryService.ExpiringBatch;
import com.homi.recipes.application.RecipeQueryService;
import com.homi.recipes.application.RecipeViews.RecipeCard;
import com.homi.shopping.application.ShoppingCommandService;
import com.homi.tasks.application.TaskQueryService;
import com.homi.tasks.application.TaskQueryService.TaskSummary;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code GET /whats-next} (API.md §8.11, FR-INT-03): gathers the user's tasks, chores and the
 * household's kitchen state from the other modules' query interfaces and lets
 * {@link WhatsNextPlanner} choose. Read-only and computed per request.
 */
@Service
public class WhatsNextService {

    private static final String HIGH_PRIORITY = "HIGH";

    private final TaskQueryService tasks;
    private final ChoreQueryService chores;
    private final PantryQueryService pantry;
    private final RecipeQueryService recipes;
    private final ShoppingCommandService shopping;
    private final HouseholdTime householdTime;

    WhatsNextService(TaskQueryService tasks, ChoreQueryService chores, PantryQueryService pantry,
                     RecipeQueryService recipes, ShoppingCommandService shopping, HouseholdTime householdTime) {
        this.tasks = tasks;
        this.chores = chores;
        this.pantry = pantry;
        this.recipes = recipes;
        this.shopping = shopping;
        this.householdTime = householdTime;
    }

    @Transactional(readOnly = true)
    public List<Item> whatsNext(UUID householdId, UUID userId) {
        LocalDateTime now = householdTime.now(householdId);
        List<Due> overdue = Stream.concat(
                tasks.findOverdue(householdId, userId, now).stream().map(WhatsNextService::task),
                chores.findOverdue(householdId, userId, now).stream().map(WhatsNextService::chore)).toList();
        List<Step> steps = tasks.findNextUnlockedSteps(householdId, userId).stream()
                .map(step -> new Step(step.taskId(), step.taskTitle(), step.stepId(), step.stepTitle()))
                .toList();
        List<Due> dueSoon = Stream.concat(
                tasks.findDueWithin(householdId, userId, now, WhatsNextPlanner.DUE_SOON).stream()
                        .map(WhatsNextService::task),
                chores.findDueToday(householdId, userId, now).stream()
                        .filter(chore -> isDueSoon(chore, now))
                        .map(WhatsNextService::chore)).toList();
        return WhatsNextPlanner.plan(new Inputs(now, overdue, steps, dueSoon, expiringToday(householdId, now),
                pantry.lowStockItems(householdId).size(), shopping.countOpen(householdId)));
    }

    private List<Expiring> expiringToday(UUID householdId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        Map<UUID, ExpiringBatch> byItem = new LinkedHashMap<>();
        pantry.expiringWithin(householdId, 0, today).forEach(batch -> byItem.putIfAbsent(batch.pantryItemId(), batch));
        return byItem.values().stream()
                .map(batch -> expiring(householdId, batch, today))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<Expiring> expiring(UUID householdId, ExpiringBatch batch, LocalDate today) {
        return pantry.ingredient(householdId, batch.ingredientId()).map(ingredient -> {
            Optional<RecipeCard> recipe = recipes.recipesUsing(householdId, batch.ingredientId(), today).stream()
                    .findFirst();
            return new Expiring(batch.pantryItemId(), ingredient.name(), recipe.map(RecipeCard::id).orElse(null),
                    recipe.map(RecipeCard::name).orElse(null));
        });
    }

    private static boolean isDueSoon(ChoreSummary chore, LocalDateTime now) {
        if (chore.dueTime() == null) {
            return false;
        }
        LocalDateTime due = chore.dueDate().atTime(chore.dueTime());
        return !due.isBefore(now) && !due.isAfter(now.plus(WhatsNextPlanner.DUE_SOON));
    }

    private static Due task(TaskSummary task) {
        return new Due(Kind.TASK, task.taskId(), task.title(), task.dueDate(), task.dueTime(),
                HIGH_PRIORITY.equals(task.priority()));
    }

    private static Due chore(ChoreSummary chore) {
        return new Due(Kind.CHORE, chore.occurrenceId(), chore.title(), chore.dueDate(), chore.dueTime(), false);
    }
}
