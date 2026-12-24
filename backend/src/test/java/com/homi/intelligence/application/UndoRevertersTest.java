package com.homi.intelligence.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.homi.common.error.ConflictException;
import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.pantry.application.PantryCommandService;
import com.homi.pantry.application.PantryCommandService.AddStock;
import com.homi.pantry.application.PantryCommandService.Deduction;
import com.homi.pantry.application.Unit;
import com.homi.pantry.application.PantryChangeReason;
import com.homi.tasks.application.TaskCommandService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** DESIGN §7.13: undo of R3 (cooking task), R5 (cooked) and R9 (restocked). */
class UndoRevertersTest {

    private static final UUID HOUSEHOLD = UUID.randomUUID();
    private static final UUID USER = UUID.randomUUID();
    private static final UUID INGREDIENT = UUID.randomUUID();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private final TaskCommandService tasks = mock(TaskCommandService.class);
    private final PantryCommandService pantry = mock(PantryCommandService.class);
    private final HouseholdTime householdTime = mock(HouseholdTime.class);
    private PantryStockReverter pantryReverter;

    @BeforeEach
    void setUp() {
        when(householdTime.today(HOUSEHOLD)).thenReturn(TODAY);
        pantryReverter = new PantryStockReverter(pantry, householdTime);
    }

    @Test
    void cookingTaskIsDeletedThroughItsMealPlan_R3() {
        UUID mealPlanId = UUID.randomUUID();
        ActionBatchChange change = change(ChangeModule.TASKS, UndoTargets.MEAL_PLAN_TASKS,
                Map.of(UndoTargets.MEAL_PLAN_ID, mealPlanId.toString()));
        MealPlanTaskReverter reverter = new MealPlanTaskReverter(tasks);

        assertThat(reverter.supports(change)).isTrue();
        reverter.revert(HOUSEHOLD, USER, change);

        verify(tasks).deleteByMealPlan(HOUSEHOLD, mealPlanId);
    }

    @Test
    void cookedAmountsAreAddedBack_R5() {
        ActionBatchChange change = change(ChangeModule.PANTRY, UndoTargets.PANTRY_ITEMS, Map.of(
                UndoTargets.INGREDIENT_ID, INGREDIENT.toString(), UndoTargets.DEDUCTED, "0.250",
                UndoTargets.UNIT, "KG", "newTotal", "0.750"));

        assertThat(pantryReverter.supports(change)).isTrue();
        pantryReverter.revert(HOUSEHOLD, USER, change);

        ArgumentCaptor<AddStock> added = ArgumentCaptor.forClass(AddStock.class);
        verify(pantry).addStock(eq(HOUSEHOLD), eq(USER), added.capture(), eq(TODAY));
        assertThat(added.getValue().ingredientId()).isEqualTo(INGREDIENT);
        assertThat(added.getValue().quantity()).isEqualByComparingTo("0.25");
        assertThat(added.getValue().unit()).isEqualTo(Unit.KG);
        assertThat(added.getValue().reason()).isEqualTo(PantryChangeReason.UNDO);
    }

    @Test
    void nothingIsAddedBackWhenNothingWasDeducted_R5() {
        ActionBatchChange change = change(ChangeModule.PANTRY, UndoTargets.PANTRY_ITEMS, Map.of(
                UndoTargets.INGREDIENT_ID, INGREDIENT.toString(), UndoTargets.DEDUCTED, "0",
                UndoTargets.UNIT, "KG"));

        pantryReverter.revert(HOUSEHOLD, USER, change);

        verify(pantry, never()).addStock(any(), any(), any(), any());
    }

    @Test
    void restockedAmountsAreTakenOutAgain_R9() {
        when(pantry.deduct(any(), any(), any(), any(), any(), any(), isNull(), any())).thenReturn(
                new Deduction(INGREDIENT, UUID.randomUUID(), Deduction.Outcome.DEDUCTED, new BigDecimal("2"),
                        BigDecimal.ZERO, BigDecimal.ZERO, Unit.PCS));
        ActionBatchChange change = change(ChangeModule.PANTRY, UndoTargets.PANTRY_ITEMS, Map.of(
                UndoTargets.INGREDIENT_ID, INGREDIENT.toString(), UndoTargets.ADDED, "2",
                UndoTargets.ADDED_UNIT, "PCS", "itemCreated", true));

        assertThat(pantryReverter.supports(change)).isTrue();
        pantryReverter.revert(HOUSEHOLD, USER, change);

        verify(pantry).deduct(HOUSEHOLD, USER, INGREDIENT, new BigDecimal("2"), Unit.PCS,
                PantryChangeReason.UNDO, null, TODAY);
    }

    @Test
    void restockThatWasAlreadyUsedCannotBeUndone_R9() {
        when(pantry.deduct(any(), any(), any(), any(), any(), any(), isNull(), any())).thenReturn(
                new Deduction(INGREDIENT, UUID.randomUUID(), Deduction.Outcome.CLAMPED, BigDecimal.ONE,
                        BigDecimal.ONE, BigDecimal.ZERO, Unit.PCS));
        ActionBatchChange change = change(ChangeModule.PANTRY, UndoTargets.PANTRY_ITEMS, Map.of(
                UndoTargets.INGREDIENT_ID, INGREDIENT.toString(), UndoTargets.ADDED, "2",
                UndoTargets.ADDED_UNIT, "PCS"));

        assertThatThrownBy(() -> pantryReverter.revert(HOUSEHOLD, USER, change))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void otherChangesAreNotClaimed() {
        ActionBatchChange shoppingCreate = new ActionBatchChange(UUID.randomUUID(), 1, ChangeModule.SHOPPING,
                ChangeType.CREATE, "shopping_items", UUID.randomUUID(), null, "Added Milk to Shopping list",
                Instant.parse("2026-12-10T08:00:00Z"));

        assertThat(pantryReverter.supports(shoppingCreate)).isFalse();
        assertThat(new MealPlanTaskReverter(tasks).supports(shoppingCreate)).isFalse();
        assertThat(pantryReverter.supports(change(ChangeModule.PANTRY, UndoTargets.PANTRY_ITEMS,
                Map.of(UndoTargets.INGREDIENT_ID, INGREDIENT.toString())))).isFalse();
    }

    private static ActionBatchChange change(ChangeModule module, String table, Map<String, Object> state) {
        return new ActionBatchChange(UUID.randomUUID(), 1, module, ChangeType.UPDATE, table, UUID.randomUUID(),
                state, "summary", Instant.parse("2026-12-10T08:00:00Z"));
    }
}
