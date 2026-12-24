package com.homi.intelligence.application;

import com.homi.accounts.application.MeService;
import com.homi.accounts.application.UserDirectory;
import com.homi.common.security.HouseholdContext;
import com.homi.homecare.application.ChoreQueryService;
import com.homi.homecare.application.ChoreQueryService.ChoreSummary;
import com.homi.household.application.HouseholdTime;
import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.application.PantryQueryService.ExpiringBatch;
import com.homi.recipes.application.RecipeQueryService;
import com.homi.recipes.application.RecipeViews.RecipeCard;
import com.homi.recipes.application.MealType;
import com.homi.tasks.application.TaskQueryService;
import com.homi.tasks.application.TaskQueryService.TaskSummary;
import com.homi.wardrobe.application.OutfitQueryService;
import com.homi.wardrobe.application.WardrobeViews.OutfitSuggestionView;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code GET /briefing/today} (API.md §8.11, FR-INT-04, J6): computed on request from the other
 * modules' query interfaces. Shown from the user's briefing time until midnight.
 */
@Service
public class BriefingService {

    /** FR-INT-04 default briefing time, used when the user's own time cannot be read. */
    public static final LocalTime DEFAULT_BRIEFING_TIME = LocalTime.of(7, 30);
    /** API.md §7.7: at most 5 items per list. */
    static final int MAX_LIST_ITEMS = 5;
    /** FR-INT-04: items expiring within 2 days. */
    static final int EXPIRING_DAYS = 2;

    private final TaskQueryService tasks;
    private final ChoreQueryService chores;
    private final PantryQueryService pantry;
    private final RecipeQueryService recipes;
    private final OutfitQueryService outfits;
    private final HouseholdTime householdTime;
    private final MeService me;
    private final UserDirectory users;
    private final Clock clock;

    BriefingService(TaskQueryService tasks, ChoreQueryService chores, PantryQueryService pantry,
                    RecipeQueryService recipes, OutfitQueryService outfits, HouseholdTime householdTime, MeService me,
                    UserDirectory users, Clock clock) {
        this.tasks = tasks;
        this.chores = chores;
        this.pantry = pantry;
        this.recipes = recipes;
        this.outfits = outfits;
        this.householdTime = householdTime;
        this.me = me;
        this.users = users;
        this.clock = clock;
    }

    /** Empty before the user's briefing time ({@code 204}). */
    @Transactional(readOnly = true)
    public Optional<Briefing> today(HouseholdContext context) {
        UUID householdId = context.requireHouseholdId();
        LocalDateTime now = householdTime.now(householdId);
        if (now.toLocalTime().isBefore(briefingTime(context))) {
            return Optional.empty();
        }
        return Optional.of(build(householdId, context.userId(), now));
    }

    /**
     * FR-INT-04: the user's own briefing time ({@code PATCH /me}), in household-local time; the
     * default if it cannot be read.
     */
    @Transactional(readOnly = true)
    public LocalTime briefingTime(HouseholdContext context) {
        // getMe fails for a deleted user, which would mark the shared transaction rollback-only.
        if (!users.findNames(List.of(context.userId())).containsKey(context.userId())) {
            return DEFAULT_BRIEFING_TIME;
        }
        LocalTime time = me.getMe(context).briefingTime();
        return time == null ? DEFAULT_BRIEFING_TIME : time;
    }

    /** The briefing at household-local {@code now}, whatever the time (also used by the briefing job). */
    @Transactional(readOnly = true)
    public Briefing build(UUID householdId, UUID userId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        List<TaskSummary> dueTasks = tasks.findDueOn(householdId, userId, now);
        List<ChoreSummary> dueChores = chores.findDueToday(householdId, userId, now);
        return new Briefing(today, clock.instant(),
                new Section(dueTasks.size(), dueTasks.stream().limit(MAX_LIST_ITEMS)
                        .map(task -> new SectionItem(task.taskId(), task.title(), task.dueTime())).toList()),
                new Section(dueChores.size(), dueChores.stream().limit(MAX_LIST_ITEMS)
                        .map(chore -> new SectionItem(chore.occurrenceId(), chore.title(), chore.dueTime())).toList()),
                expiringSoon(householdId, today),
                pantry.lowStockItems(householdId).size(),
                recipes.topRecipeFor(householdId, nextMeal(now.toLocalTime()), today).orElse(null),
                outfits.suggestionFor(householdId, userId, today).orElse(null),
                chores.findMissedOn(householdId, userId, today.minusDays(1)).stream().limit(MAX_LIST_ITEMS)
                        .map(MissedChore::from).toList());
    }

    private List<ExpiringItem> expiringSoon(UUID householdId, LocalDate today) {
        Map<UUID, ExpiringBatch> soonestPerItem = new LinkedHashMap<>();
        pantry.expiringWithin(householdId, EXPIRING_DAYS, today)
                .forEach(batch -> soonestPerItem.putIfAbsent(batch.pantryItemId(), batch));
        Map<UUID, PantryQueryService.IngredientRef> names = pantry.ingredients(householdId,
                soonestPerItem.values().stream().map(ExpiringBatch::ingredientId).toList());
        return soonestPerItem.values().stream()
                .limit(MAX_LIST_ITEMS)
                .map(batch -> new ExpiringItem(batch.pantryItemId(),
                        Optional.ofNullable(names.get(batch.ingredientId()))
                                .map(PantryQueryService.IngredientRef::name).orElse(""),
                        batch.expiryDate()))
                .toList();
    }

    /** The next meal from the household-local time; the briefing at 07:30 suggests breakfast. */
    static MealType nextMeal(LocalTime time) {
        if (time.isBefore(LocalTime.of(10, 0))) {
            return MealType.BREAKFAST;
        }
        if (time.isBefore(LocalTime.of(15, 0))) {
            return MealType.LUNCH;
        }
        if (time.isBefore(LocalTime.of(18, 0))) {
            return MealType.SNACK;
        }
        return MealType.DINNER;
    }

    /** API.md §7.7 {@code Briefing}. Empty sections are returned empty; the UI hides them. */
    public record Briefing(LocalDate date, Instant generatedAt, Section tasksToday, Section choresToday,
                           List<ExpiringItem> expiringSoon, int lowStockCount, RecipeCard mealSuggestion,
                           OutfitSuggestionView outfitSuggestion, List<MissedChore> missedYesterday) {
    }

    public record Section(int count, List<SectionItem> items) {
    }

    public record SectionItem(UUID id, String title, LocalTime dueTime) {
    }

    @Schema(name = "BriefingExpiringItem")
    public record ExpiringItem(UUID pantryItemId, String name, LocalDate expiryDate) {
    }

    /** The fields of {@code ChoreOccurrence} that {@link ChoreQueryService} provides. */
    public record MissedChore(UUID id, UUID choreId, String title, LocalDate dueDate, LocalTime dueTime,
                              String status) {

        static MissedChore from(ChoreSummary chore) {
            return new MissedChore(chore.occurrenceId(), chore.choreId(), chore.title(), chore.dueDate(),
                    chore.dueTime(), chore.status());
        }
    }
}
