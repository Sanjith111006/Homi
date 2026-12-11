package com.homi.shopping.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.database.PostgresIntegrationTest;
import com.homi.database.TestHouseholds;
import com.homi.pantry.application.Unit;
import com.homi.shopping.application.ShoppingCommandService.AddOutcome;
import com.homi.shopping.application.ShoppingCommandService.AddRequest;
import com.homi.shopping.application.ShoppingService.CompletedLine;
import com.homi.shopping.application.ShoppingService.ShoppingItemView;
import com.homi.shopping.domain.ShoppingSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@RecordApplicationEvents
class ShoppingServiceIntegrationTest extends PostgresIntegrationTest {

    @Autowired private JdbcClient jdbc;
    @Autowired private ShoppingService shopping;
    @Autowired private ShoppingCommandService commands;
    @Autowired private ApplicationEvents events;

    private TestHouseholds.Created home;
    private UUID eggs;
    private UUID onion;

    @BeforeEach
    void createHousehold() {
        home = TestHouseholds.create(jdbc);
        eggs = TestHouseholds.systemIngredient(jdbc, "eggs");
        onion = TestHouseholds.systemIngredient(jdbc, "onion");
    }

    @Test
    void addingTheSameIngredientMergesQuantitiesInTheLinesUnit() {
        ShoppingService.AddResult first = shopping.addManually(home.householdId(), home.userId(), eggs, null,
                new BigDecimal("6"), Unit.PCS);
        ShoppingService.AddResult second = shopping.addManually(home.householdId(), home.userId(), eggs, null,
                BigDecimal.ONE, Unit.DOZEN);

        assertThat(first.created()).isTrue();
        assertThat(second.created()).isFalse();
        assertThat(second.item().quantity()).isEqualByComparingTo("18");
        assertThat(second.item().unit()).isEqualTo(Unit.PCS);
        assertThat(second.item().sources()).hasSize(2);
    }

    @Test
    void ruleSourceKeysMakeAddsIdempotent() {
        AddRequest lowStock = AddRequest.ingredient(eggs, new BigDecimal("12"), Unit.PCS, ShoppingSource.LOW_STOCK,
                null, "R1:pantry_item:test");

        commands.addOrMerge(home.householdId(), null, lowStock);
        AddOutcome again = commands.addOrMerge(home.householdId(), null, lowStock);

        assertThat(again.result()).isEqualTo(AddOutcome.Result.ALREADY_ADDED);
        assertThat(shopping.list(home.householdId())).singleElement()
                .satisfies(item -> assertThat(item.quantity()).isEqualByComparingTo("12"));
    }

    @Test
    void removingAMealPlansContributionSubtractsItAndDeletesLinesLeftWithoutSources() {
        UUID mealPlan = mealPlan();
        commands.addOrMerge(home.householdId(), null, AddRequest.ingredient(eggs, new BigDecimal("6"), Unit.PCS,
                ShoppingSource.LOW_STOCK, null, null));
        commands.addOrMerge(home.householdId(), null, AddRequest.ingredient(eggs, new BigDecimal("3"), Unit.PCS,
                ShoppingSource.RECIPE, mealPlan, null));
        commands.addOrMerge(home.householdId(), null, AddRequest.ingredient(onion, new BigDecimal("200"), Unit.G,
                ShoppingSource.RECIPE, mealPlan, null));

        commands.removeMealPlanContributions(home.householdId(), mealPlan);

        assertThat(shopping.list(home.householdId())).singleElement().satisfies(item -> {
            assertThat(item.displayName()).isEqualTo("Eggs");
            assertThat(item.quantity()).isEqualByComparingTo("6");
        });
    }

    @Test
    void untickingIsRefusedWhenTheItemIsAlreadyOnTheListAgain() {
        UUID first = shopping.addManually(home.householdId(), home.userId(), eggs, null, null, null).item().id();
        shopping.update(home.householdId(), home.userId(), first, null, null, true);
        shopping.addManually(home.householdId(), home.userId(), eggs, null, null, null);

        assertThatThrownBy(() -> shopping.update(home.householdId(), home.userId(), first, null, null, false))
                .isInstanceOf(HomiException.class)
                .satisfies(thrown -> assertThat(((HomiException) thrown).code()).isEqualTo(ErrorCode.DUPLICATE));
    }

    @Test
    void doneShoppingRemovesTickedLinesAndPublishesOnlyCatalogueItems() {
        UUID eggsLine = shopping.addManually(home.householdId(), home.userId(), eggs, null, new BigDecimal("12"), Unit.PCS)
                .item().id();
        UUID soapLine = shopping.addManually(home.householdId(), home.userId(), null, "Dish soap", null, null).item().id();
        UUID onionLine = shopping.addManually(home.householdId(), home.userId(), onion, null, null, null).item().id();
        shopping.update(home.householdId(), home.userId(), eggsLine, null, null, true);
        shopping.update(home.householdId(), home.userId(), soapLine, null, null, true);

        assertThatThrownBy(() -> shopping.completeShopping(home.householdId(), home.userId(),
                List.of(new CompletedLine(onionLine, BigDecimal.ONE, Unit.KG, null)), null))
                .isInstanceOf(HomiException.class);
        ShoppingCompleted completed = shopping.completeShopping(home.householdId(), home.userId(), List.of(
                new CompletedLine(eggsLine, new BigDecimal("12"), Unit.PCS, LocalDate.of(2027, 1, 30)),
                new CompletedLine(soapLine, null, null, null)), null);

        assertThat(completed.items()).singleElement().satisfies(item -> assertThat(item.ingredientId()).isEqualTo(eggs));
        assertThat(events.stream(ShoppingCompleted.class)).hasSize(1);
        assertThat(shopping.list(home.householdId())).extracting(ShoppingItemView::id).containsExactly(onionLine);
    }

    @Test
    void listPutsBoughtItemsLastAndExportGroupsByCategory() {
        UUID eggsLine = shopping.addManually(home.householdId(), home.userId(), eggs, null, new BigDecimal("12"), Unit.PCS)
                .item().id();
        shopping.addManually(home.householdId(), home.userId(), onion, null, new BigDecimal("1.5"), Unit.KG);
        shopping.addManually(home.householdId(), home.userId(), null, "Dish soap", null, null);
        shopping.update(home.householdId(), home.userId(), eggsLine, null, null, true);

        assertThat(shopping.list(home.householdId())).extracting(ShoppingItemView::displayName)
                .containsExactly("Onion", "Dish soap", "Eggs");
        assertThat(shopping.exportAsText(home.householdId())).isEqualTo("""
                Vegetables
                - Onion (1.5 kg)

                Other
                - Dish soap
                """);
    }

    private UUID mealPlan() {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO meal_plans (id, household_id, recipe_name, planned_date, planned_time, servings)
                VALUES (?, ?, 'Test meal', ?, ?, 2)""")
                .params(id, home.householdId(), LocalDate.of(2027, 1, 15), LocalTime.of(20, 0))
                .update();
        return id;
    }
}
