package com.homi.wardrobe.domain;

import static com.homi.wardrobe.domain.Clothes.TODAY;
import static com.homi.wardrobe.domain.Clothes.garment;
import static com.homi.wardrobe.domain.Clothes.weather;
import static com.homi.wardrobe.domain.Occasion.CASUAL;
import static com.homi.wardrobe.domain.Occasion.FORMAL;
import static com.homi.wardrobe.domain.Occasion.PARTY;
import static org.assertj.core.api.Assertions.assertThat;

import com.homi.wardrobe.domain.TripPlanner.Day;
import com.homi.wardrobe.domain.TripPlanner.Plan;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** ADR 0032: the travel backpack. */
class TripPlannerTest {

    private final List<Garment> wardrobe = List.of(
            garment("White tee", ClothingCategory.TOP, ClothingColour.WHITE, Warmth.LIGHT, CASUAL),
            garment("Grey tee", ClothingCategory.TOP, ClothingColour.GREY, Warmth.LIGHT, CASUAL),
            garment("Navy polo", ClothingCategory.TOP, ClothingColour.NAVY, Warmth.LIGHT, CASUAL),
            garment("Olive shirt", ClothingCategory.TOP, ClothingColour.OLIVE, Warmth.MEDIUM, CASUAL),
            garment("Jeans", ClothingCategory.BOTTOM, ClothingColour.BLUE, Warmth.MEDIUM, CASUAL),
            garment("Chinos", ClothingCategory.BOTTOM, ClothingColour.BEIGE, Warmth.MEDIUM, CASUAL),
            garment("Sneakers", ClothingCategory.FOOTWEAR, ClothingColour.WHITE, Warmth.MEDIUM, CASUAL),
            garment("Loafers", ClothingCategory.FOOTWEAR, ClothingColour.BROWN, Warmth.MEDIUM, CASUAL),
            garment("Parka", ClothingCategory.OUTERWEAR, ClothingColour.BLACK, Warmth.WARM, CASUAL));

    @Test
    void sharesPurposesBetweenCasualTravelDays() {
        assertThat(TripPlanner.spreadOccasions(5, List.of(FORMAL, PARTY)))
                .containsExactly(CASUAL, FORMAL, PARTY, FORMAL, CASUAL);
        assertThat(TripPlanner.spreadOccasions(2, List.of(FORMAL))).containsExactly(FORMAL, FORMAL);
    }

    @Test
    void reWearsShoesAndBottomsButChangesTops() {
        Plan plan = TripPlanner.plan(wardrobe, days(4, 24, 0), BagSize.BACKPACK);

        assertThat(plan.days()).allSatisfy(day -> assertThat(day.look()).isPresent());
        assertThat(count(plan, ClothingCategory.FOOTWEAR)).isEqualTo(1);
        assertThat(count(plan, ClothingCategory.TOP)).isEqualTo(4);
        assertThat(plan.spaceUsed()).isLessThanOrEqualTo(plan.capacity());
        assertThat(plan.clothes()).anySatisfy(item -> assertThat(item.wornDates()).hasSize(4));
    }

    @Test
    void theFirstOutfitIsWornNotPacked() {
        Plan plan = TripPlanner.plan(wardrobe, days(1, 24, 0), BagSize.DAYPACK);

        assertThat(plan.clothes()).allMatch(TripPlanner.PackedGarment::wornInTransit);
        assertThat(plan.spaceUsed()).isZero();
    }

    @Test
    void packsForTheWeather() {
        Plan cold = TripPlanner.plan(wardrobe, days(3, 4, 90), BagSize.BACKPACK);

        assertThat(cold.clothes()).extracting(item -> item.garment().label()).contains("Parka");
        assertThat(codes(cold)).contains("THERMALS", "UMBRELLA").doesNotContain("SUNSCREEN");
        assertThat(cold.gaps()).extracting(WardrobeGaps.Gap::title).anyMatch(title -> title.contains("rain jacket"));
        assertThat(codes(TripPlanner.plan(wardrobe, days(3, 34, 0), BagSize.BACKPACK)))
                .contains("SUNSCREEN").doesNotContain("THERMALS", "UMBRELLA");
    }

    @Test
    void aDayWithoutAnOutfitSaysWhatToAdd() {
        Plan plan = TripPlanner.plan(wardrobe, List.of(new Day(TODAY, FORMAL, Optional.empty())), BagSize.SUITCASE);

        assertThat(plan.days().get(0).look()).isEmpty();
        assertThat(plan.gaps()).extracting(WardrobeGaps.Gap::category)
                .contains(ClothingCategory.TOP, ClothingCategory.BOTTOM, ClothingCategory.FOOTWEAR);
        assertThat(TripPlanner.plan(List.of(), days(2, 20, 0), BagSize.DAYPACK).clothes()).isEmpty();
    }

    private static List<Day> days(int count, int feelsLike, int rain) {
        List<Day> days = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            days.add(new Day(TODAY.plusDays(i), CASUAL, Optional.of(weather(TODAY.plusDays(i), feelsLike, rain))));
        }
        return days;
    }

    private static long count(Plan plan, ClothingCategory category) {
        return plan.clothes().stream().filter(item -> item.garment().category() == category).count();
    }

    private static List<String> codes(Plan plan) {
        return plan.essentials().stream().map(TripPlanner.Essential::code).toList();
    }
}
