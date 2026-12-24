package com.homi.pantry.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.homi.database.PostgresIntegrationTest;
import com.homi.database.TestHouseholds;
import com.homi.pantry.domain.Ingredient;
import com.homi.pantry.application.IngredientCategory;
import com.homi.pantry.domain.PantryBatch;
import com.homi.pantry.application.PantryChangeReason;
import com.homi.pantry.domain.PantryItem;
import com.homi.pantry.domain.PantryLogEntry;
import com.homi.pantry.domain.StorageLocation;
import com.homi.pantry.application.Unit;

import jakarta.persistence.EntityManager;

import org.postgresql.util.PSQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class PantryPersistenceIntegrationTest extends PostgresIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 15);

    @Autowired private JdbcClient jdbc;
    @Autowired private EntityManager entityManager;
    @Autowired private IngredientRepository ingredients;
    @Autowired private PantryItemRepository items;
    @Autowired private PantryBatchRepository batches;
    @Autowired private PantryLogRepository log;

    private TestHouseholds.Created home;
    private TestHouseholds.Created otherHome;

    @BeforeEach
    void createHouseholds() {
        home = TestHouseholds.create(jdbc);
        otherHome = TestHouseholds.create(jdbc);
    }

    @Test
    void customIngredientIsVisibleOnlyToItsHousehold() {
        Ingredient custom = ingredients.save(
                Ingredient.custom(home.householdId(), "Grandma's pickle", IngredientCategory.CONDIMENTS, Unit.G));
        flushAndClear();

        assertThat(ingredients.findVisible(custom.getId(), home.householdId())).isPresent();
        assertThat(ingredients.findVisible(custom.getId(), otherHome.householdId())).isEmpty();
        assertThat(ingredients.findVisibleByName(otherHome.householdId(), "grandma's pickle")).isEmpty();
    }

    @Test
    void systemIngredientsAreVisibleToEveryHousehold() {
        UUID rice = TestHouseholds.systemIngredient(jdbc, "rice");

        assertThat(ingredients.findVisible(rice, home.householdId())).isPresent();
        assertThat(ingredients.findVisible(rice, otherHome.householdId())).isPresent();
    }

    @Test
    void searchMatchesNamesAndAliasesByPrefixWithNamesFirst() {
        List<String> byAlias = ingredients.searchVisible(home.householdId(), "aloo", 10).stream()
                .map(Ingredient::getName).toList();
        List<String> byName = ingredients.searchVisible(home.householdId(), "pot", 10).stream()
                .map(Ingredient::getName).toList();

        assertThat(byAlias).contains("Potato");
        assertThat(byName).first().isEqualTo("Potato");
    }

    @Test
    void pantryItemsAreScopedToTheirHousehold() {
        PantryItem item = items.save(item(home, "rice", Unit.KG));
        flushAndClear();

        assertThat(items.findByIdAndHouseholdId(item.getId(), home.householdId())).isPresent();
        assertThat(items.findByIdAndHouseholdId(item.getId(), otherHome.householdId())).isEmpty();
    }

    @Test
    void anIngredientAppearsOnceInAHouseholdPantry() {
        items.save(item(home, "rice", Unit.KG));
        items.save(item(home, "rice", Unit.G));

        assertThatThrownBy(this::flushAndClear).hasRootCauseInstanceOf(PSQLException.class);
    }

    @Test
    void batchesComeEarliestExpiryFirstWithUndatedLast() {
        PantryItem item = items.save(item(home, "milk", Unit.ML));
        batches.save(new PantryBatch(item, new BigDecimal("500"), null));
        batches.save(new PantryBatch(item, new BigDecimal("500"), TODAY.plusDays(5)));
        batches.save(new PantryBatch(item, new BigDecimal("500"), TODAY.plusDays(1)));
        flushAndClear();

        assertThat(batches.findForItem(home.householdId(), item.getId()))
                .extracting(PantryBatch::getExpiryDate)
                .containsExactly(TODAY.plusDays(1), TODAY.plusDays(5), null);
        assertThat(batches.findForItem(otherHome.householdId(), item.getId())).isEmpty();
    }

    @Test
    void findsTheBatchToMergeIntoIncludingTheUndatedOne() {
        PantryItem item = items.save(item(home, "rice", Unit.KG));
        PantryBatch undated = batches.save(new PantryBatch(item, new BigDecimal("2"), null));
        PantryBatch dated = batches.save(new PantryBatch(item, new BigDecimal("1"), TODAY));
        flushAndClear();

        assertThat(batches.findForMerge(home.householdId(), item.getId(), null)).map(PantryBatch::getId)
                .contains(undated.getId());
        assertThat(batches.findForMerge(home.householdId(), item.getId(), TODAY)).map(PantryBatch::getId)
                .contains(dated.getId());
        assertThat(batches.findForMerge(home.householdId(), item.getId(), TODAY.plusDays(1))).isEmpty();
    }

    @Test
    void secondUndatedBatchForTheSameItemIsRejected() {
        PantryItem item = items.save(item(home, "rice", Unit.KG));
        batches.save(new PantryBatch(item, BigDecimal.ONE, null));
        batches.save(new PantryBatch(item, BigDecimal.ONE, null));

        assertThatThrownBy(this::flushAndClear).hasRootCauseInstanceOf(PSQLException.class);
    }

    @Test
    void outOfStockDateStartsAtZeroAndClearsWhenRestocked() {
        PantryItem item = items.save(item(home, "eggs", Unit.PCS));
        item.recordTotal(BigDecimal.ZERO, TODAY, home.userId());
        item.recordTotal(BigDecimal.ZERO, TODAY.plusDays(1), home.userId());
        flushAndClear();

        PantryItem reloaded = items.findByIdAndHouseholdId(item.getId(), home.householdId()).orElseThrow();
        assertThat(reloaded.getOutOfStockSince()).isEqualTo(TODAY);

        reloaded.recordTotal(new BigDecimal("6"), TODAY.plusDays(2), home.userId());
        flushAndClear();
        assertThat(items.findById(item.getId()).orElseThrow().getOutOfStockSince()).isNull();
    }

    @Test
    void logIsReturnedNewestFirst() throws InterruptedException {
        PantryItem item = items.save(item(home, "rice", Unit.KG));
        log.save(new PantryLogEntry(item, new BigDecimal("2"), PantryChangeReason.SHOPPING, home.userId(), null));
        flushAndClear();
        Thread.sleep(5);
        log.save(new PantryLogEntry(item, new BigDecimal("-0.5"), PantryChangeReason.COOKED, home.userId(), null));
        flushAndClear();

        assertThat(log.findByHouseholdIdAndPantryItemIdOrderByCreatedAtDesc(home.householdId(), item.getId(),
                        PageRequest.of(0, 10)))
                .extracting(PantryLogEntry::getReason)
                .containsExactly(PantryChangeReason.COOKED, PantryChangeReason.SHOPPING);
    }

    @Test
    void zeroChangesAreNotLogged() {
        PantryItem item = items.save(item(home, "rice", Unit.KG));

        assertThatThrownBy(() -> new PantryLogEntry(item, BigDecimal.ZERO, PantryChangeReason.MANUAL, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private PantryItem item(TestHouseholds.Created household, String seedKey, Unit unit) {
        return new PantryItem(household.householdId(), TestHouseholds.systemIngredient(jdbc, seedKey), unit,
                BigDecimal.ZERO, StorageLocation.SHELF, household.userId());
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
