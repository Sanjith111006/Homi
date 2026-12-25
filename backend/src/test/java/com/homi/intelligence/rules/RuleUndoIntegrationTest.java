package com.homi.intelligence.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionBatchRecorder.Trigger;
import com.homi.common.web.ActionResult;
import com.homi.common.web.ActionResult.LinkedChanges;
import com.homi.pantry.application.Unit;
import com.homi.recipes.application.MealCookedConfirmed;
import com.homi.shopping.application.ShoppingCompleted;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Session;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * R1, R5 and R9 with a real database, and undoing them (DESIGN §7.13). The events are published
 * here inside an action batch, exactly as the recipes and shopping modules publish them.
 */
class RuleUndoIntegrationTest extends IntegrationTest {

    @Autowired
    private ActionBatchRecorder recorder;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transactions;

    private UUID householdId;
    private Session owner;
    private UUID grain;

    /** 300 g in stock; low at 100 g. */
    @BeforeEach
    void stockThePantry() throws Exception {
        var household = api.ownerWithHousehold("Asha", "Rao family");
        householdId = household.id();
        owner = household.owner();
        grain = UUID.fromString(api.read(mvc.perform(api.asJson(post("/api/v1/ingredients"), owner,
                                Map.of("name", "Zz grain " + UUID.randomUUID().toString().substring(0, 8),
                                        "category", "GRAINS_PULSES", "canonicalUnit", "G", "defaultThreshold", 100)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse())
                .get("id").asText());
        mvc.perform(api.asJson(post("/api/v1/pantry-items"), owner,
                        Map.of("ingredientId", grain, "quantity", Map.of("amount", 300, "unit", "G"))))
                .andExpect(status().isCreated());
    }

    @Test
    void cookingUntilStockIsLowAddsItToTheListAndUndoReversesBoth_R1_R5() throws Exception {
        LinkedChanges changes = cook("250");

        assertThat(changes.changes()).extracting(ActionResult.Change::module)
                .containsExactlyInAnyOrder("PANTRY", "SHOPPING");
        pantryTotal(50);
        shoppingList().andExpect(jsonPath("$", hasSize(1)));

        undo(changes).andExpect(status().isOk())
                .andExpect(jsonPath("$.undoneChanges", hasSize(2)))
                .andExpect(jsonPath("$.undoneChanges", hasItem(containsString("to Shopping list"))));
        pantryTotal(300);
        shoppingList().andExpect(jsonPath("$", hasSize(0)));

        // The undone item does not block the rule the next time stock runs low.
        cook("250");
        shoppingList().andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void usingUpAnItemThatWasAlreadyLowPutsItBackOnTheListOnce_R1() throws Exception {
        cook("250");
        String itemId = api.read(shoppingList().andReturn().getResponse()).get(0).get("id").asText();
        mvc.perform(delete("/api/v1/shopping-items/" + itemId).with(owner.auth()))
                .andExpect(status().isNoContent());
        shoppingList().andExpect(jsonPath("$", hasSize(0)));

        LinkedChanges changes = cook("50");

        assertThat(changes.changes()).extracting(ActionResult.Change::module)
                .containsExactlyInAnyOrder("PANTRY", "SHOPPING");
        pantryTotal(0);
        shoppingList().andExpect(jsonPath("$", hasSize(1)));

        undo(changes).andExpect(status().isOk());
        pantryTotal(50);
        shoppingList().andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void usingUpAnItemThatIsStillOnTheListDoesNotAddItTwice_R1() throws Exception {
        cook("250");
        cook("50");

        pantryTotal(0);
        shoppingList().andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void anItemSomeoneAlsoAddedByHandStaysOnTheList_R1() throws Exception {
        LinkedChanges changes = cook("250");
        mvc.perform(api.asJson(post("/api/v1/shopping-items"), owner,
                        Map.of("ingredientId", grain, "quantity", Map.of("amount", 1, "unit", "KG"))))
                .andExpect(status().is2xxSuccessful());

        undo(changes).andExpect(status().isOk());

        pantryTotal(300);
        shoppingList().andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void anItemAlreadyBoughtMakesTheWholeUndoFail_R1() throws Exception {
        LinkedChanges changes = cook("250");
        String itemId = api.read(shoppingList().andReturn().getResponse()).get(0).get("id").asText();
        mvc.perform(api.asJson(patch("/api/v1/shopping-items/" + itemId), owner, Map.of("bought", true)))
                .andExpect(status().isOk());

        undo(changes).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("UNDO_CONFLICT"));

        pantryTotal(50);
        shoppingList().andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void restockingIsUndone_R9() throws Exception {
        LinkedChanges changes = act(Trigger.SHOPPING_COMPLETED, batchId -> new ShoppingCompleted(householdId,
                owner.userId(), List.of(new ShoppingCompleted.Item(grain, new BigDecimal("500"), Unit.G,
                        LocalDate.of(2026, 12, 20))), batchId));
        pantryTotal(800);

        undo(changes).andExpect(status().isOk());

        pantryTotal(300);
    }

    private LinkedChanges cook(String grams) {
        return act(Trigger.COOK_CONFIRMED, batchId -> new MealCookedConfirmed(householdId, owner.userId(),
                UUID.randomUUID(), List.of(new MealCookedConfirmed.Deduction(grain, new BigDecimal(grams), Unit.G)),
                batchId));
    }

    private LinkedChanges act(Trigger trigger, Function<UUID, Object> event) {
        UUID batchId = recorder.start(householdId, owner.userId(), trigger);
        transactions.executeWithoutResult(status -> events.publishEvent(event.apply(batchId)));
        LinkedChanges changes = recorder.attach(ActionResult.of("done")).linkedChanges();
        assertThat(changes.actionBatchId()).isEqualTo(batchId);
        return changes;
    }

    private ResultActions undo(LinkedChanges changes) throws Exception {
        return mvc.perform(post("/api/v1/action-batches/" + changes.actionBatchId() + "/undo").with(owner.auth())
                .header("Idempotency-Key", UUID.randomUUID().toString()));
    }

    private ResultActions shoppingList() throws Exception {
        return mvc.perform(get("/api/v1/shopping-items").with(owner.auth())).andExpect(status().isOk());
    }

    private void pantryTotal(int grams) throws Exception {
        mvc.perform(get("/api/v1/pantry-items").with(owner.auth()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].totalQuantity").value(grams));
    }
}
