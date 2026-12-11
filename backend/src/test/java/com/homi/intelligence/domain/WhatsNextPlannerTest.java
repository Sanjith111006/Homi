package com.homi.intelligence.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.homi.intelligence.domain.WhatsNextPlanner.Due;
import com.homi.intelligence.domain.WhatsNextPlanner.Expiring;
import com.homi.intelligence.domain.WhatsNextPlanner.Inputs;
import com.homi.intelligence.domain.WhatsNextPlanner.Item;
import com.homi.intelligence.domain.WhatsNextPlanner.Kind;
import com.homi.intelligence.domain.WhatsNextPlanner.QuickAction;
import com.homi.intelligence.domain.WhatsNextPlanner.Severity;
import com.homi.intelligence.domain.WhatsNextPlanner.Step;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** US-70, FR-INT-03: What's Next picks at most 3 actions in a fixed priority order. */
class WhatsNextPlannerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    private static final LocalDateTime NOW = TODAY.atTime(13, 30);

    @Test
    void nothingToDoGivesAnEmptyList() {
        assertThat(WhatsNextPlanner.plan(inputs(List.of(), List.of(), List.of(), List.of(), 0, 0))).isEmpty();
    }

    @Test
    void overdueHighPriorityComesFirstThenStepsThenDueSoon() {
        Due lowOverdue = task("Pay bill", TODAY, LocalTime.of(9, 0), false);
        Due highOverdue = task("Submit form", TODAY, LocalTime.of(11, 0), true);
        Step step = new Step(UUID.randomUUID(), "Laundry", UUID.randomUUID(), "Hang clothes");
        Due soon = task("Call plumber", TODAY, LocalTime.of(14, 0), false);

        List<Item> items = WhatsNextPlanner.plan(inputs(List.of(lowOverdue, highOverdue), List.of(step), List.of(soon),
                List.of(), 0, 0));

        assertThat(items).extracting(Item::title).containsExactly("Submit form", "Pay bill", "Hang clothes");
        assertThat(items).extracting(Item::rank).containsExactly(1, 2, 3);
        assertThat(items.get(0).reason()).isEqualTo("Was due at 11:00 AM");
        assertThat(items.get(0).reasonSeverity()).isEqualTo(Severity.DANGER);
        assertThat(items.get(2).reason()).isEqualTo("Next step of Laundry");
        assertThat(items.get(2).quickAction()).isEqualTo(QuickAction.COMPLETE_TASK);
    }

    @Test
    void overdueReasonsDependOnTheDay() {
        Due yesterday = task("A", TODAY.minusDays(1), null, false);
        Due older = task("B", LocalDate.of(2026, 12, 5), null, false);

        List<Item> items = WhatsNextPlanner.plan(inputs(List.of(yesterday, older), List.of(), List.of(), List.of(),
                0, 0));

        assertThat(items).extracting(Item::reason).containsExactly("Overdue since 5 Dec", "Was due yesterday");
    }

    @Test
    void dueSoonShowsMinutesAndChoresOpenHomecare() {
        Due chore = new Due(Kind.CHORE, UUID.randomUUID(), "Water plants", TODAY, LocalTime.of(14, 15), false);

        Item item = WhatsNextPlanner.plan(inputs(List.of(), List.of(), List.of(chore), List.of(), 0, 0)).get(0);

        assertThat(item.reason()).isEqualTo("Due in 45 min");
        assertThat(item.reasonSeverity()).isEqualTo(Severity.ATTENTION);
        assertThat(item.targetPath()).isEqualTo("/homecare");
        assertThat(item.quickAction()).isEqualTo(QuickAction.COMPLETE_CHORE);
    }

    @Test
    void expiringItemsSuggestARecipeAndGroceryRunNeedsFiveOpenItems() {
        UUID recipeId = UUID.randomUUID();
        Expiring milk = new Expiring(UUID.randomUUID(), "Milk", recipeId, "Kheer");

        List<Item> fewItems = WhatsNextPlanner.plan(inputs(List.of(), List.of(), List.of(), List.of(milk), 2, 4));
        List<Item> manyItems = WhatsNextPlanner.plan(inputs(List.of(), List.of(), List.of(), List.of(milk), 2, 5));

        assertThat(fewItems).extracting(Item::kind).containsExactly(Kind.EXPIRING_ITEM);
        assertThat(fewItems.get(0).reason()).isEqualTo("Try Kheer");
        assertThat(fewItems.get(0).targetPath()).isEqualTo("/kitchen/recipes/" + recipeId);
        assertThat(manyItems).extracting(Item::kind).containsExactly(Kind.EXPIRING_ITEM, Kind.GROCERY_RUN);
        assertThat(manyItems.get(1).targetId()).isNull();
    }

    @Test
    void neverMoreThanThreeAndNoDuplicates() {
        Due overdue = task("Same", TODAY, LocalTime.of(9, 0), false);
        List<Due> many = List.of(overdue, task("B", TODAY, LocalTime.of(10, 0), false),
                task("C", TODAY, LocalTime.of(11, 0), false), task("D", TODAY, LocalTime.of(12, 0), false));

        List<Item> items = WhatsNextPlanner.plan(inputs(many, List.of(), List.of(overdue), List.of(), 0, 0));

        assertThat(items).hasSize(WhatsNextPlanner.MAX_ITEMS);
        assertThat(items).extracting(Item::targetId).doesNotHaveDuplicates();
    }

    private static Due task(String title, LocalDate date, LocalTime time, boolean high) {
        return new Due(Kind.TASK, UUID.randomUUID(), title, date, time, high);
    }

    private static Inputs inputs(List<Due> overdue, List<Step> steps, List<Due> soon, List<Expiring> expiring,
                                 int lowStock, long openShopping) {
        return new Inputs(NOW, overdue, steps, soon, expiring, lowStock, openShopping);
    }
}
