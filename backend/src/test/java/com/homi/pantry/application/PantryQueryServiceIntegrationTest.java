package com.homi.pantry.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import com.homi.database.PostgresIntegrationTest;
import com.homi.database.TestHouseholds;
import com.homi.pantry.application.PantryQueryService.IngredientStock;
import com.homi.pantry.application.PantryQueryService.StockState;
import com.homi.pantry.domain.PantryBatch;
import com.homi.pantry.domain.PantryItem;
import com.homi.pantry.domain.StorageLocation;
import com.homi.pantry.domain.Unit;
import com.homi.pantry.persistence.PantryBatchRepository;
import com.homi.pantry.persistence.PantryItemRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class PantryQueryServiceIntegrationTest extends PostgresIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 15);

    @Autowired private JdbcClient jdbc;
    @Autowired private EntityManager entityManager;
    @Autowired private PantryItemRepository items;
    @Autowired private PantryBatchRepository batches;
    @Autowired private PantryQueryService pantry;

    private TestHouseholds.Created home;
    private TestHouseholds.Created otherHome;

    @BeforeEach
    void createHouseholds() {
        home = TestHouseholds.create(jdbc);
        otherHome = TestHouseholds.create(jdbc);
    }

    @Test
    void convertsStockToTheRequestedUnit() {
        PantryItem rice = item(home, "rice", Unit.G, "0");
        batch(rice, "1000", null);
        batch(rice, "500", TODAY.plusDays(30));

        IngredientStock stock = stockOf(rice.getIngredientId(), Unit.KG);

        assertThat(stock.state()).isEqualTo(StockState.AVAILABLE);
        assertThat(stock.amount()).isEqualByComparingTo("1.5");
        assertThat(stock.isExpiringSoon()).isFalse();
    }

    @Test
    void reportsAUnitThatCannotBeConverted() {
        PantryItem eggs = item(home, "eggs", Unit.PCS, "0");
        batch(eggs, "6", null);

        assertThat(stockOf(eggs.getIngredientId(), Unit.G).state()).isEqualTo(StockState.UNIT_MISMATCH);
    }

    @Test
    void reportsIngredientsNotInThePantryIncludingOtherHouseholdsStock() {
        PantryItem othersRice = item(otherHome, "rice", Unit.G, "0");
        batch(othersRice, "1000", null);

        assertThat(stockOf(othersRice.getIngredientId(), Unit.G).state()).isEqualTo(StockState.NOT_IN_PANTRY);
    }

    @Test
    void flagsStockExpiringWithinTwoDaysButNotEmptyBatches() {
        PantryItem spinach = item(home, "spinach", Unit.G, "0");
        batch(spinach, "200", TODAY.plusDays(2));
        PantryItem paneer = item(home, "paneer", Unit.G, "0");
        batch(paneer, "0", TODAY.plusDays(1));
        batch(paneer, "200", TODAY.plusDays(10));

        assertThat(stockOf(spinach.getIngredientId(), Unit.G).isExpiringSoon()).isTrue();
        assertThat(stockOf(paneer.getIngredientId(), Unit.G).isExpiringSoon()).isFalse();
    }

    @Test
    void listsBatchesExpiringWithinTheWindowSoonestFirst() {
        PantryItem milk = item(home, "milk", Unit.ML, "0");
        PantryBatch tomorrow = batch(milk, "500", TODAY.plusDays(1));
        PantryBatch today = batch(milk, "500", TODAY);
        batch(milk, "500", TODAY.minusDays(1));
        batch(milk, "500", TODAY.plusDays(4));
        PantryItem othersMilk = item(otherHome, "milk", Unit.ML, "0");
        batch(othersMilk, "500", TODAY);

        assertThat(pantry.expiringWithin(home.householdId(), 2, TODAY))
                .extracting(PantryQueryService.ExpiringBatch::batchId)
                .containsExactly(today.getId(), tomorrow.getId());
    }

    @Test
    void listsItemsAtOrBelowTheirThresholdIncludingOutOfStock() {
        PantryItem dal = item(home, "toor_dal", Unit.G, "500");
        batch(dal, "300", null);
        PantryItem eggs = item(home, "eggs", Unit.PCS, "6");
        PantryItem rice = item(home, "rice", Unit.G, "1000");
        batch(rice, "5000", null);
        PantryItem atThreshold = item(home, "onion", Unit.G, "500");
        batch(atThreshold, "500", null);

        assertThat(pantry.lowStockItems(home.householdId()))
                .extracting(PantryQueryService.LowStockItem::pantryItemId)
                .containsExactlyInAnyOrder(dal.getId(), eggs.getId(), atThreshold.getId());
    }

    private IngredientStock stockOf(UUID ingredientId, Unit unit) {
        entityManager.flush();
        return pantry.stockFor(home.householdId(), Map.of(ingredientId, unit), TODAY).get(ingredientId);
    }

    private PantryItem item(TestHouseholds.Created household, String seedKey, Unit unit, String threshold) {
        return items.save(new PantryItem(household.householdId(), TestHouseholds.systemIngredient(jdbc, seedKey), unit,
                new BigDecimal(threshold), StorageLocation.SHELF, household.userId()));
    }

    private PantryBatch batch(PantryItem item, String quantity, LocalDate expiry) {
        return batches.save(new PantryBatch(item, new BigDecimal(quantity), expiry));
    }
}
