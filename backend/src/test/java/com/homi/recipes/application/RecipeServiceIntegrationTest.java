package com.homi.recipes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.database.PostgresIntegrationTest;
import com.homi.database.TestHouseholds;
import com.homi.pantry.application.PantryCommandService;
import com.homi.pantry.domain.PantryChangeReason;
import com.homi.pantry.application.Unit;
import com.homi.recipes.application.RecipeViews.ConfirmedDeduction;
import com.homi.recipes.application.RecipeViews.DeductionLine;
import com.homi.recipes.application.RecipeViews.IngredientInput;
import com.homi.recipes.application.RecipeViews.MealPlanView;
import com.homi.recipes.application.RecipeViews.RecipeCard;
import com.homi.recipes.application.RecipeViews.RecipeDetail;
import com.homi.recipes.application.RecipeViews.RecipeFilter;
import com.homi.recipes.application.RecipeViews.RecipeInput;
import com.homi.recipes.domain.AvailabilityState;
import com.homi.recipes.domain.Cuisine;
import com.homi.recipes.domain.Diet;
import com.homi.recipes.domain.Difficulty;
import com.homi.recipes.domain.MealPlanStatus;
import com.homi.recipes.domain.MealType;
import com.homi.shopping.application.ShoppingCommandService;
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
class RecipeServiceIntegrationTest extends PostgresIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 15);

    @Autowired private JdbcClient jdbc;
    @Autowired private RecipeService recipes;
    @Autowired private PantryCommandService pantry;
    @Autowired private ShoppingCommandService shopping;
    @Autowired private ApplicationEvents events;

    private TestHouseholds.Created home;
    private UUID rice;
    private UUID onion;
    private UUID paneer;
    private UUID tomato;
    private UUID salt;

    @BeforeEach
    void createHousehold() {
        home = TestHouseholds.create(jdbc);
        rice = TestHouseholds.systemIngredient(jdbc, "rice");
        onion = TestHouseholds.systemIngredient(jdbc, "onion");
        paneer = TestHouseholds.systemIngredient(jdbc, "paneer");
        tomato = TestHouseholds.systemIngredient(jdbc, "tomato");
        salt = TestHouseholds.systemIngredient(jdbc, "salt");
        jdbc.sql("INSERT INTO household_pantry_staples (household_id, ingredient_id) VALUES (?, ?)")
                .params(home.householdId(), salt).update();
    }

    @Test
    void ranksByMatchScoreAndHidesWeakMatchesUnlessShowAll() {
        UUID riceDish = create("Zz test rice", List.of(line(rice, "200", Unit.G, true), line(onion, "100", Unit.G, false)));
        UUID paneerDish = create("Zz test paneer", List.of(line(paneer, "200", Unit.G, true), line(tomato, "100", Unit.G, false)));
        stock(rice, "1", Unit.KG);
        stock(onion, "500", Unit.G);

        List<RecipeCard> all = recipes.list(home.householdId(), home.userId(), filter("zz test", true), TODAY);
        List<RecipeCard> shown = recipes.list(home.householdId(), home.userId(), filter("zz test", false), TODAY);

        assertThat(all).extracting(RecipeCard::id).containsExactly(riceDish, paneerDish);
        assertThat(all.get(0).matchScore()).isEqualTo(100);
        assertThat(all.get(1).missingEssential()).containsExactly("Paneer");
        assertThat(shown).extracting(RecipeCard::id).containsExactly(riceDish);
    }

    @Test
    void staplesCountAsAvailable() {
        create("Zz test salted rice", List.of(line(rice, "200", Unit.G, true), line(salt, "5", Unit.G, false)));

        assertThat(recipes.list(home.householdId(), home.userId(), filter("zz test", true), TODAY))
                .singleElement().satisfies(card -> assertThat(card.matchScore()).isEqualTo(50));
    }

    @Test
    void detailScalesToTheRequestedServingsAndShowsWhatTheHouseholdHas() {
        UUID dish = create("Zz test rice", List.of(line(rice, "200", Unit.G, true)));
        stock(rice, "300", Unit.G);

        RecipeDetail detail = recipes.detail(home.householdId(), home.userId(), false, dish, 4, TODAY);

        assertThat(detail.availability()).singleElement().satisfies(line -> {
            assertThat(line.needed()).isEqualByComparingTo("400");
            assertThat(line.have()).isEqualByComparingTo("300");
            assertThat(line.state()).isEqualTo(AvailabilityState.NOT_ENOUGH);
        });
        assertThat(detail.canEdit()).isTrue();
    }

    @Test
    void cookThisSavesThePlanAndPublishesRecipeScheduled() {
        UUID dish = create("Zz test rice", List.of(line(rice, "200", Unit.G, true)));

        MealPlanView plan = recipes.cookThis(home.householdId(), home.userId(), dish, TODAY.plusDays(1),
                MealType.DINNER.defaultTime(), 3, null, TODAY);

        assertThat(plan.status()).isEqualTo(MealPlanStatus.PLANNED);
        assertThat(events.stream(RecipeScheduled.class)).singleElement()
                .satisfies(event -> assertThat(event.mealPlanId()).isEqualTo(plan.id()));
        assertErrorCode(() -> recipes.cookThis(home.householdId(), home.userId(), dish, TODAY.plusDays(14),
                LocalTime.NOON, 2, null, TODAY), ErrorCode.VALIDATION_FAILED);
        assertErrorCode(() -> recipes.mealPlans(home.householdId(), TODAY, TODAY.plusDays(14), null),
                ErrorCode.VALIDATION_FAILED);
        assertThat(recipes.mealPlans(home.householdId(), TODAY, TODAY.plusDays(13), null)).hasSize(1);
    }

    @Test
    void cancellingRemovesTheMealsShoppingContributionsOnce() {
        UUID dish = create("Zz test paneer", List.of(line(paneer, "200", Unit.G, true)));
        MealPlanView plan = recipes.cookThis(home.householdId(), home.userId(), dish, TODAY, LocalTime.of(20, 0), 2,
                null, TODAY);
        shopping.addOrMerge(home.householdId(), null, ShoppingCommandService.AddRequest.ingredient(paneer,
                new BigDecimal("200"), Unit.G, ShoppingSource.RECIPE, plan.id(), "R2:test:" + plan.id()));

        recipes.cancel(home.householdId(), plan.id(), null);

        assertThat(shopping.countOpen(home.householdId())).isZero();
        assertThat(events.stream(MealPlanCancelled.class)).hasSize(1);
        assertErrorCode(() -> recipes.cancel(home.householdId(), plan.id(), null), ErrorCode.INVALID_STATE);
    }

    @Test
    void deductionPreviewLeavesOutStaplesAndShowsWhatRemains() {
        UUID dish = create("Zz test rice", List.of(line(rice, "200", Unit.G, true), line(salt, "5", Unit.G, false),
                line(onion, "100", Unit.G, false)));
        stock(rice, "1", Unit.KG);
        MealPlanView plan = recipes.cookThis(home.householdId(), home.userId(), dish, TODAY, LocalTime.NOON, 2, null, TODAY);

        List<DeductionLine> lines = recipes.deductionPreview(home.householdId(), plan.id(), TODAY).lines();

        assertThat(lines).extracting(line -> line.ingredient().name()).containsExactly("Rice", "Onion");
        assertThat(lines.get(0).currentlyHave()).isEqualByComparingTo("1");
        assertThat(lines.get(0).remainingAfter()).isEqualByComparingTo("0.8");
        assertThat(lines.get(0).pantryUnit()).isEqualTo(Unit.KG);
        assertThat(lines.get(1).pantryItemId()).isNull();
        assertThat(lines.get(1).state()).isEqualTo(AvailabilityState.MISSING);
    }

    @Test
    void confirmingCookedMarksThePlanAndPublishesTheDeductionsOnce() {
        UUID dish = create("Zz test rice", List.of(line(rice, "200", Unit.G, true)));
        MealPlanView plan = recipes.cookThis(home.householdId(), home.userId(), dish, TODAY, LocalTime.NOON, 2, null, TODAY);

        MealPlanView cooked = recipes.confirmCooked(home.householdId(), home.userId(), plan.id(),
                List.of(new ConfirmedDeduction(rice, new BigDecimal("200"), Unit.G)), null);

        assertThat(cooked.status()).isEqualTo(MealPlanStatus.COOKED);
        assertThat(cooked.cookedAt()).isNotNull();
        assertThat(events.stream(MealCookedConfirmed.class)).singleElement()
                .satisfies(event -> assertThat(event.deductions()).hasSize(1));
        assertErrorCode(() -> recipes.confirmCooked(home.householdId(), home.userId(), plan.id(), List.of(), null),
                ErrorCode.INVALID_STATE);
    }

    @Test
    void editingChecksVersionRightsAndSystemRecipes() {
        UUID dish = create("Zz test rice", List.of(line(rice, "200", Unit.G, true)));
        RecipeDetail before = recipes.detail(home.householdId(), home.userId(), false, dish, null, TODAY);
        UUID systemRecipe = jdbc.sql("SELECT id FROM recipes WHERE seed_key = 'dal_tadka'").query(UUID.class).single();
        UUID someoneElse = UUID.randomUUID();

        RecipeDetail after = recipes.update(home.householdId(), home.userId(), false, dish, before.version(),
                input("Zz test rice, more", List.of(line(rice, "300", Unit.G, true))), TODAY);

        assertThat(after.availability()).singleElement()
                .satisfies(line -> assertThat(line.needed()).isEqualByComparingTo("300"));
        assertErrorCode(() -> recipes.update(home.householdId(), home.userId(), false, dish, before.version(),
                input("Stale", List.of(line(rice, "1", Unit.G, true))), TODAY), ErrorCode.STALE_VERSION);
        assertErrorCode(() -> recipes.update(home.householdId(), someoneElse, false, dish, after.version(),
                input("Not mine", List.of(line(rice, "1", Unit.G, true))), TODAY), ErrorCode.FORBIDDEN_ACTION);
        assertErrorCode(() -> recipes.update(home.householdId(), home.userId(), true, systemRecipe, 0,
                input("Mine now", List.of(line(rice, "1", Unit.G, true))), TODAY), ErrorCode.SYSTEM_RECIPE_READ_ONLY);
    }

    @Test
    void deletingARecipeWithPlannedMealsNeedsConfirmation() {
        UUID dish = create("Zz test rice", List.of(line(rice, "200", Unit.G, true)));
        MealPlanView plan = recipes.cookThis(home.householdId(), home.userId(), dish, TODAY, LocalTime.NOON, 2, null, TODAY);

        assertErrorCode(() -> recipes.delete(home.householdId(), home.userId(), false, dish, false, null), ErrorCode.IN_USE);
        recipes.delete(home.householdId(), home.userId(), false, dish, true, null);

        assertThat(recipes.mealPlans(home.householdId(), TODAY, TODAY, Set.of(MealPlanStatus.CANCELLED)))
                .singleElement().satisfies(cancelled -> {
                    assertThat(cancelled.id()).isEqualTo(plan.id());
                    assertThat(cancelled.recipeId()).isNull();
                });
    }

    @Test
    void dietFilterIncludesStricterDiets() {
        assertThat(RecipeService.suits(Diet.VEGAN, Diet.VEGETARIAN)).isTrue();
        assertThat(RecipeService.suits(Diet.EGGETARIAN, Diet.VEGETARIAN)).isFalse();
        assertThat(RecipeService.suits(Diet.VEGETARIAN, Diet.NON_VEGETARIAN)).isTrue();
    }

    private UUID create(String name, List<IngredientInput> lines) {
        return recipes.create(home.householdId(), home.userId(), input(name, lines), TODAY).card().id();
    }

    private static RecipeInput input(String name, List<IngredientInput> lines) {
        return new RecipeInput(name, null, Cuisine.INDIAN, Diet.VEGETARIAN, List.of(MealType.DINNER), 20,
                Difficulty.EASY, 2, List.of("Cook it."), lines);
    }

    private static IngredientInput line(UUID ingredientId, String quantity, Unit unit, boolean essential) {
        return new IngredientInput(ingredientId, new BigDecimal(quantity), unit, essential);
    }

    private static RecipeFilter filter(String q, boolean showAll) {
        return new RecipeFilter(null, null, null, null, null, false, null, q, showAll);
    }

    private void stock(UUID ingredientId, String quantity, Unit unit) {
        pantry.addStock(home.householdId(), home.userId(), new PantryCommandService.AddStock(ingredientId,
                new BigDecimal(quantity), unit, null, PantryChangeReason.MANUAL, null, null, null), TODAY);
    }

    private static void assertErrorCode(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOf(HomiException.class)
                .satisfies(thrown -> assertThat(((HomiException) thrown).code()).isEqualTo(code));
    }
}
