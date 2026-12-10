package com.homi.pantry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.database.PostgresIntegrationTest;
import com.homi.database.TestHouseholds;
import com.homi.pantry.application.PantryCommandService.AddStock;
import com.homi.pantry.application.PantryCommandService.Deduction;
import com.homi.pantry.application.PantryViews.ListQuery;
import com.homi.pantry.application.PantryViews.PantryItemView;
import com.homi.pantry.domain.BatchStatus;
import com.homi.pantry.domain.IngredientCategory;
import com.homi.pantry.domain.PantryChangeReason;
import com.homi.pantry.domain.PantryItemStatus;
import com.homi.pantry.domain.Unit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@RecordApplicationEvents
class PantryServiceIntegrationTest extends PostgresIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 15);

    @Autowired private JdbcClient jdbc;
    @Autowired private PantryService pantry;
    @Autowired private PantryCommandService commands;
    @Autowired private IngredientService ingredients;
    @Autowired private ApplicationEvents events;

    private TestHouseholds.Created home;
    private UUID rice;
    private UUID eggs;

    @BeforeEach
    void createHousehold() {
        home = TestHouseholds.create(jdbc);
        rice = TestHouseholds.systemIngredient(jdbc, "rice");
        eggs = TestHouseholds.systemIngredient(jdbc, "eggs");
    }

    @Test
    void addingStockCreatesTheItemThenMergesIntoTheSameExpiryBatch() {
        PantryViews.AddResult first = pantry.addStock(home.householdId(), home.userId(), add(rice, "1", Unit.KG, TODAY.plusDays(30)), TODAY);
        PantryViews.AddResult second = pantry.addStock(home.householdId(), home.userId(), add(rice, "500", Unit.G, TODAY.plusDays(30)), TODAY);

        assertThat(first.created()).isTrue();
        assertThat(second.created()).isFalse();
        assertThat(second.item().unit()).isEqualTo(Unit.KG);
        assertThat(second.item().total()).isEqualByComparingTo("1.5");
        assertThat(second.item().batches()).singleElement()
                .satisfies(batch -> assertThat(batch.quantity()).isEqualByComparingTo("1.5"));
    }

    @Test
    void aNewItemTakesTheIngredientDefaultThresholdInItsUnit() {
        PantryItemView item = pantry.addStock(home.householdId(), home.userId(), add(rice, "5", Unit.KG, null), TODAY).item();

        assertThat(item.lowStockThreshold()).isEqualByComparingTo("1");
    }

    @Test
    void rejectsAnUnconvertibleUnitAnUnknownIngredientAndAnExpiryOutOfRange() {
        pantry.addStock(home.householdId(), home.userId(), add(eggs, "6", Unit.PCS, null), TODAY);
        TestHouseholds.Created other = TestHouseholds.create(jdbc);
        UUID othersCustom = ingredients.createCustom(other.householdId(), "Secret sauce", IngredientCategory.CONDIMENTS,
                Unit.ML, null).id();

        assertErrorCode(() -> pantry.addStock(home.householdId(), home.userId(), add(eggs, "100", Unit.G, null), TODAY),
                ErrorCode.UNIT_INCOMPATIBLE);
        assertErrorCode(() -> pantry.addStock(home.householdId(), home.userId(), add(othersCustom, "1", Unit.ML, null), TODAY),
                ErrorCode.NOT_FOUND);
        assertErrorCode(() -> pantry.addStock(home.householdId(), home.userId(),
                add(rice, "1", Unit.KG, TODAY.minusDays(31)), TODAY), ErrorCode.VALIDATION_FAILED);
    }

    @Test
    void negativeAdjustmentsTakeTheEarliestExpiryFirstAndRemoveEmptyBatches() {
        UUID milk = TestHouseholds.systemIngredient(jdbc, "milk");
        pantry.addStock(home.householdId(), home.userId(), add(milk, "500", Unit.ML, TODAY.plusDays(1)), TODAY);
        UUID itemId = pantry.addStock(home.householdId(), home.userId(), add(milk, "1000", Unit.ML, TODAY.plusDays(5)), TODAY)
                .item().id();

        PantryViews.AdjustResult result = pantry.adjust(home.householdId(), home.userId(), itemId,
                new BigDecimal("-700"), false, null, null, TODAY);

        assertThat(result.clamped()).isFalse();
        assertThat(result.item().batches()).singleElement().satisfies(batch -> {
            assertThat(batch.expiryDate()).isEqualTo(TODAY.plusDays(5));
            assertThat(batch.quantity()).isEqualByComparingTo("800");
        });
        assertThat(pantry.log(home.householdId(), itemId, PageRequest.of(0, 1)).getContent()).singleElement()
                .satisfies(entry -> assertThat(entry.changeAmount()).isEqualByComparingTo("-700"));
    }

    @Test
    void overDeductionClampsAtZeroAndStartsTheOutOfStockDate() {
        UUID itemId = pantry.addStock(home.householdId(), home.userId(), add(eggs, "6", Unit.PCS, null), TODAY).item().id();

        PantryViews.AdjustResult result = pantry.adjust(home.householdId(), home.userId(), itemId,
                new BigDecimal("-10"), false, null, null, TODAY);

        assertThat(result.clamped()).isTrue();
        assertThat(result.item().total()).isEqualByComparingTo("0");
        assertThat(result.item().outOfStockSince()).isEqualTo(TODAY);
        assertThat(result.item().statuses()).contains(PantryItemStatus.OUT_OF_STOCK);
    }

    @Test
    void usedItAllAndAPositiveDeltaWork() {
        UUID itemId = pantry.addStock(home.householdId(), home.userId(), add(eggs, "6", Unit.PCS, TODAY.plusDays(10)), TODAY)
                .item().id();

        assertThat(pantry.adjust(home.householdId(), home.userId(), itemId, null, true, null, null, TODAY).item().total())
                .isEqualByComparingTo("0");
        PantryItemView restocked = pantry.adjust(home.householdId(), home.userId(), itemId, new BigDecimal("12"), false,
                null, null, TODAY).item();
        assertThat(restocked.total()).isEqualByComparingTo("12");
        assertThat(restocked.outOfStockSince()).isNull();
        assertThat(restocked.batches()).singleElement().satisfies(batch -> assertThat(batch.expiryDate()).isNull());
    }

    @Test
    void lowStockIsPublishedOnlyWhenADecreaseCrossesTheThreshold() {
        UUID dal = TestHouseholds.systemIngredient(jdbc, "toor_dal");
        UUID itemId = pantry.addStock(home.householdId(), home.userId(), new AddStock(dal, new BigDecimal("800"), Unit.G,
                null, PantryChangeReason.MANUAL, null, new BigDecimal("500"), null), TODAY).item().id();

        pantry.adjust(home.householdId(), home.userId(), itemId, new BigDecimal("-200"), false, null, null, TODAY);
        pantry.adjust(home.householdId(), home.userId(), itemId, new BigDecimal("-200"), false, null, null, TODAY);
        pantry.adjust(home.householdId(), home.userId(), itemId, new BigDecimal("-100"), false, null, null, TODAY);

        assertThat(events.stream(PantryItemLowStock.class)).singleElement()
                .satisfies(event -> assertThat(event.total()).isEqualByComparingTo("400"));
        assertThat(events.stream(PantryItemChanged.class)).hasSize(4);
    }

    @Test
    void expiredBatchesCanBeDiscardedOrKeptButFreshOnesCannot() {
        UUID milk = TestHouseholds.systemIngredient(jdbc, "milk");
        pantry.addStock(home.householdId(), home.userId(), add(milk, "500", Unit.ML, TODAY.minusDays(2)), TODAY);
        PantryItemView item = pantry.addStock(home.householdId(), home.userId(), add(milk, "300", Unit.ML, TODAY.minusDays(1)), TODAY).item();
        pantry.addStock(home.householdId(), home.userId(), add(milk, "1000", Unit.ML, TODAY.plusDays(5)), TODAY);
        UUID older = item.batches().get(0).id();
        UUID newer = item.batches().get(1).id();
        UUID fresh = pantry.get(home.householdId(), item.id(), TODAY).batches().get(2).id();

        PantryItemView afterDiscard = pantry.discardBatch(home.householdId(), home.userId(), older, null, TODAY);
        PantryItemView afterKeep = pantry.keepBatch(home.householdId(), newer, TODAY);

        assertThat(afterDiscard.total()).isEqualByComparingTo("1300");
        assertThat(afterKeep.batches()).extracting(PantryViews.BatchView::status)
                .containsExactly(BatchStatus.EXPIRED_KEPT, BatchStatus.OK);
        assertThat(afterKeep.statuses()).doesNotContain(PantryItemStatus.EXPIRED);
        assertErrorCode(() -> pantry.discardBatch(home.householdId(), home.userId(), fresh, null, TODAY),
                ErrorCode.INVALID_STATE);
    }

    @Test
    void listFiltersByStatusAndHidesLongOutOfStockItems() {
        UUID dal = TestHouseholds.systemIngredient(jdbc, "toor_dal");
        pantry.addStock(home.householdId(), home.userId(), new AddStock(dal, new BigDecimal("300"), Unit.G, null,
                PantryChangeReason.MANUAL, null, new BigDecimal("500"), null), TODAY);
        pantry.addStock(home.householdId(), home.userId(), add(rice, "5", Unit.KG, null), TODAY);
        UUID eggsItem = pantry.addStock(home.householdId(), home.userId(), add(eggs, "6", Unit.PCS, null), TODAY.minusDays(10))
                .item().id();
        pantry.adjust(home.householdId(), home.userId(), eggsItem, null, true, null, null, TODAY.minusDays(10));

        ListQuery lowStock = new ListQuery(Set.of(PantryItemStatus.LOW_STOCK), null, null, null, false, null);
        ListQuery lowStockWithHidden = new ListQuery(Set.of(PantryItemStatus.LOW_STOCK), null, null, null, true, null);

        assertThat(pantry.list(home.householdId(), lowStock, TODAY)).extracting(view -> view.ingredient().name())
                .containsExactly("Toor dal");
        assertThat(pantry.list(home.householdId(), lowStockWithHidden, TODAY)).extracting(view -> view.ingredient().name())
                .containsExactly("Eggs", "Toor dal");
    }

    @Test
    void deductForRuleFiveReportsMissingAndUnconvertibleStock() {
        pantry.addStock(home.householdId(), home.userId(), add(eggs, "6", Unit.PCS, null), TODAY);

        assertThat(commands.deduct(home.householdId(), home.userId(), rice, BigDecimal.ONE, Unit.KG,
                PantryChangeReason.COOKED, null, TODAY).outcome()).isEqualTo(Deduction.Outcome.NOT_IN_PANTRY);
        assertThat(commands.deduct(home.householdId(), home.userId(), eggs, BigDecimal.ONE, Unit.G,
                PantryChangeReason.COOKED, null, TODAY).outcome()).isEqualTo(Deduction.Outcome.UNIT_INCOMPATIBLE);
        Deduction deducted = commands.deduct(home.householdId(), home.userId(), eggs, BigDecimal.ONE, Unit.DOZEN,
                PantryChangeReason.COOKED, null, TODAY);
        assertThat(deducted.outcome()).isEqualTo(Deduction.Outcome.CLAMPED);
        assertThat(deducted.deducted()).isEqualByComparingTo("6");
        assertThat(deducted.shortfall()).isEqualByComparingTo("6");
    }

    @Test
    void customIngredientsCannotDuplicateANameAndSearchTakesInputLiterally() {
        HomiException duplicate = (HomiException) org.assertj.core.api.Assertions.catchThrowable(() ->
                ingredients.createCustom(home.householdId(), "  RICE ", IngredientCategory.OTHER, Unit.G, null));

        assertThat(duplicate.code()).isEqualTo(ErrorCode.DUPLICATE);
        assertThat(((PantryQueryService.IngredientRef) duplicate.current()).id()).isEqualTo(rice);
        assertThat(ingredients.search(home.householdId(), "%", 10)).isEmpty();
        assertThat(ingredients.search(home.householdId(), "ric", 10)).extracting(PantryQueryService.IngredientRef::name)
                .contains("Rice");
    }

    private static AddStock add(UUID ingredientId, String quantity, Unit unit, LocalDate expiry) {
        return new AddStock(ingredientId, new BigDecimal(quantity), unit, expiry, PantryChangeReason.MANUAL, null, null,
                null);
    }

    private static void assertErrorCode(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOf(HomiException.class)
                .satisfies(thrown -> assertThat(((HomiException) thrown).code()).isEqualTo(code));
    }
}
