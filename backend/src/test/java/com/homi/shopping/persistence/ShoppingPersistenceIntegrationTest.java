package com.homi.shopping.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import com.homi.database.PostgresIntegrationTest;
import com.homi.database.TestHouseholds;
import com.homi.shopping.domain.ShoppingItem;
import com.homi.shopping.domain.ShoppingItemSource;
import com.homi.shopping.application.ShoppingSource;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class ShoppingPersistenceIntegrationTest extends PostgresIntegrationTest {

    @Autowired private JdbcClient jdbc;
    @Autowired private EntityManager entityManager;
    @Autowired private ShoppingItemRepository shopping;

    private TestHouseholds.Created home;
    private TestHouseholds.Created otherHome;
    private UUID eggs;

    @BeforeEach
    void createHouseholds() {
        home = TestHouseholds.create(jdbc);
        otherHome = TestHouseholds.create(jdbc);
        eggs = TestHouseholds.systemIngredient(jdbc, "eggs");
    }

    @Test
    void findsTheOpenLineToMergeIntoWithItsSources() {
        ShoppingItem item = ShoppingItem.forIngredient(home.householdId(), eggs, new BigDecimal("6"), "PCS", home.userId());
        item.addSource(ShoppingSource.LOW_STOCK, null, "low-stock:test", new BigDecimal("6"));
        item.addSource(ShoppingSource.MANUAL, null, null, null);
        shopping.save(item);
        flushAndClear();

        assertThat(shopping.findByHouseholdIdAndIngredientIdAndBoughtFalse(home.householdId(), eggs)).isPresent();
        assertThat(shopping.findByHouseholdIdAndIngredientIdAndBoughtFalse(otherHome.householdId(), eggs)).isEmpty();
        assertThat(shopping.findOpenWithSources(home.householdId())).singleElement()
                .satisfies(open -> assertThat(open.getSources()).extracting(ShoppingItemSource::getSource)
                        .containsExactlyInAnyOrder(ShoppingSource.LOW_STOCK, ShoppingSource.MANUAL));
        assertThat(shopping.existsSourceKey("low-stock:test")).isTrue();
        assertThat(shopping.existsSourceKey("low-stock:other")).isFalse();
    }

    @Test
    void customNamesMatchIgnoringCase() {
        shopping.save(ShoppingItem.custom(home.householdId(), "Dish soap", null, null, home.userId()));
        flushAndClear();

        assertThat(shopping.findOpenByCustomName(home.householdId(), "DISH SOAP")).isPresent();
        assertThat(shopping.findOpenByCustomName(otherHome.householdId(), "dish soap")).isEmpty();
    }

    @Test
    void aBoughtLineLeavesRoomForANewOpenOne() {
        ShoppingItem first = shopping.save(
                ShoppingItem.forIngredient(home.householdId(), eggs, new BigDecimal("6"), "PCS", home.userId()));
        first.markBought(home.userId(), Instant.parse("2027-01-15T10:00:00Z"));
        flushAndClear();

        shopping.save(ShoppingItem.forIngredient(home.householdId(), eggs, new BigDecimal("12"), "PCS", home.userId()));
        flushAndClear();

        assertThat(shopping.findByHouseholdIdAndBoughtTrue(home.householdId())).hasSize(1);
        assertThat(shopping.countByHouseholdIdAndBoughtFalse(home.householdId())).isOne();
    }

    @Test
    void removingAMealPlansContributionsDeletesOnlyThoseSources() {
        UUID mealPlan = mealPlan();
        ShoppingItem item = ShoppingItem.forIngredient(home.householdId(), eggs, new BigDecimal("9"), "PCS", home.userId());
        item.addSource(ShoppingSource.RECIPE, mealPlan, null, new BigDecimal("3"));
        item.addSource(ShoppingSource.LOW_STOCK, null, null, new BigDecimal("6"));
        shopping.save(item);
        flushAndClear();

        ShoppingItem loaded = shopping.findByIdAndHouseholdId(item.getId(), home.householdId()).orElseThrow();
        loaded.removeSourcesForMealPlan(mealPlan);
        flushAndClear();

        assertThat(jdbc.sql("SELECT source FROM shopping_item_sources WHERE shopping_item_id = ?")
                .param(item.getId()).query(String.class).list()).containsExactly("LOW_STOCK");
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

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
