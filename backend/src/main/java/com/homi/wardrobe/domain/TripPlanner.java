package com.homi.wardrobe.domain;

import com.homi.wardrobe.domain.DayWeather.Band;
import com.homi.wardrobe.domain.Stylist.Look;
import com.homi.wardrobe.domain.WardrobeGaps.Gap;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Plans a trip's outfits so they fit the bag (ADR 0032). Pure. Each day gets the outfit that suits
 * its occasion and weather, with a bonus for re-wearing bottoms, shoes and layers that are already
 * packed and a penalty for repeating tops. The first day's outfit is worn, not packed.
 */
public final class TripPlanner {

    public static final int MAX_DAYS = 21;
    private static final int TOP_REPEAT_PENALTY = 25;
    private static final int BOTTOM_REPEAT_PENALTY = 12;
    private static final int BOTTOM_WEARS_BEFORE_WASH = 3;
    /** Underwear and socks are packed for at most a week; longer trips do laundry. */
    private static final int MAX_SETS_BEFORE_WASH = 7;

    private TripPlanner() {
    }

    public record Day(LocalDate date, Occasion occasion, Optional<DayWeather> weather) {
    }

    /** @param look empty when the wardrobe has no outfit for the day's occasion */
    public record DayPlan(Day day, Optional<Look> look) {
    }

    /** @param wornDates the days it is worn; {@code wornInTransit} pieces take no space in the bag */
    public record PackedGarment(Garment garment, List<LocalDate> wornDates, boolean wornInTransit) {
    }

    public record Essential(String code, String label, int quantity, String reason) {
    }

    public record Plan(List<DayPlan> days, List<PackedGarment> clothes, List<Essential> essentials, int spaceUsed,
                       int capacity, List<String> tips, List<Gap> gaps) {
    }

    /** First and last day are for travelling, so casual; the days between share the purposes in turn. */
    public static List<Occasion> spreadOccasions(int days, List<Occasion> purposes) {
        List<Occasion> spread = new ArrayList<>();
        boolean travelDays = days >= 3;
        for (int i = 0; i < days; i++) {
            boolean travelling = travelDays && (i == 0 || i == days - 1);
            spread.add(travelling ? Occasion.CASUAL : purposes.get((travelDays ? i - 1 : i) % purposes.size()));
        }
        return List.copyOf(spread);
    }

    public static Plan plan(Collection<Garment> wardrobe, List<Day> days, BagSize bag) {
        Map<UUID, Integer> wears = new HashMap<>();
        Map<UUID, List<LocalDate>> dates = new HashMap<>();
        Map<UUID, Garment> packed = new LinkedHashMap<>();
        // Wear dates at home say nothing about a trip, so they must not steer it.
        List<Garment> clothes = wardrobe.stream().map(TripPlanner::withoutHistory).toList();
        List<DayPlan> plans = new ArrayList<>();
        for (Day day : days) {
            Optional<Look> look = Stylist.looks(clothes, StyleRequest.forOccasion(day.occasion()), day.weather(),
                            day.date()).stream()
                    .max(Comparator.comparingInt(candidate -> candidate.score() + packingBonus(candidate, wears, bag)));
            look.ifPresent(chosen -> chosen.pieces().forEach(garment -> {
                UUID id = garment.piece().id();
                packed.putIfAbsent(id, garment);
                wears.merge(id, 1, Integer::sum);
                dates.computeIfAbsent(id, key -> new ArrayList<>()).add(day.date());
            }));
            plans.add(new DayPlan(day, look.map(chosen -> forTrip(chosen, wears))));
        }
        Set<UUID> inTransit = plans.get(0).look().map(Look::ids).orElse(Set.of());
        List<PackedGarment> list = packed.values().stream()
                .sorted(Comparator.comparing(Garment::category).thenComparing(Garment::label))
                .map(garment -> new PackedGarment(garment, List.copyOf(dates.get(garment.piece().id())),
                        inTransit.contains(garment.piece().id())))
                .toList();
        int space = list.stream().filter(item -> !item.wornInTransit()).mapToInt(item -> space(item.garment())).sum();
        return new Plan(List.copyOf(plans), list, essentials(days, list), space, bag.capacity(),
                tips(list, wears, space, bag), gaps(clothes, days));
    }

    private static int packingBonus(Look look, Map<UUID, Integer> wears, BagSize bag) {
        int bonus = 0;
        for (Garment garment : look.pieces()) {
            int worn = wears.getOrDefault(garment.piece().id(), 0);
            int weight = bag.reuseWeight() * space(garment) / 2;
            bonus += worn > 0 ? weight : -weight;
            if (garment.category() == ClothingCategory.TOP || garment.category().isOnePiece()) {
                bonus -= worn * TOP_REPEAT_PENALTY;
            } else if (garment.category() == ClothingCategory.BOTTOM && worn >= BOTTOM_WEARS_BEFORE_WASH) {
                bonus -= (worn - BOTTOM_WEARS_BEFORE_WASH + 1) * BOTTOM_REPEAT_PENALTY;
            }
        }
        return bonus;
    }

    /** "Not worn yet" means nothing on a trip; re-wearing does. */
    private static Look forTrip(Look look, Map<UUID, Integer> wears) {
        List<String> pros = new ArrayList<>(look.pros());
        pros.removeIf(reason -> reason.startsWith("You haven't worn"));
        List<String> cons = new ArrayList<>(look.cons());
        long reused = look.pieces().stream().filter(garment -> wears.get(garment.piece().id()) > 1).count();
        if (reused > 0) {
            pros.add("Re-wears " + reused + (reused == 1 ? " piece" : " pieces") + " you have already packed");
        }
        look.pieces().stream()
                .filter(garment -> garment.category() == ClothingCategory.TOP
                        && wears.get(garment.piece().id()) > 1)
                .findFirst()
                .ifPresent(garment -> cons.add("Your " + Stylist.lower(garment.label()) + " needs a wash first"));
        return new Look(look.pieces(), look.score(), look.aspects(), List.copyOf(pros), List.copyOf(cons));
    }

    private static Garment withoutHistory(Garment garment) {
        OutfitEngine.Piece piece = garment.piece();
        return new Garment(new OutfitEngine.Piece(piece.id(), piece.category(), piece.type(), piece.colour(),
                piece.occasions(), piece.seasons(), Optional.empty()), garment.label(), garment.pattern(), garment.warmth(),
                garment.rainReady(), garment.needsReview());
    }

    static int space(Garment garment) {
        return switch (garment.category()) {
            case OUTERWEAR -> garment.warmth() == Warmth.WARM ? 4 : 3;
            case FOOTWEAR -> 3;
            case BOTTOM, DRESS, KURTA_SET -> 2;
            case TOP -> 1;
            case ACCESSORY -> garment.isJewellery() ? 0 : 1;
        };
    }

    private static List<Essential> essentials(List<Day> days, List<PackedGarment> clothes) {
        int sets = Math.min(days.size() + 1, MAX_SETS_BEFORE_WASH);
        List<Essential> list = new ArrayList<>();
        list.add(new Essential("UNDERWEAR", "Underwear", sets, days.size() >= MAX_SETS_BEFORE_WASH
                ? "A week's worth; wash once on the way" : "One per day and a spare"));
        list.add(new Essential("SOCKS", "Pairs of socks", Math.max(2, sets - 1), "For closed shoes"));
        list.add(new Essential("SLEEPWEAR", "Sleepwear", 1, "Re-worn every night"));
        list.add(new Essential("TOILETRIES", "Toiletries", 1, "Travel sizes save space"));
        list.add(new Essential("CHARGER", "Phone charger", 1, "Easy to forget"));
        list.add(new Essential("ID_TICKETS", "ID and tickets", 1, "Keep them within reach"));
        boolean hasRainPiece = clothes.stream().anyMatch(item -> item.garment().rainReady());
        long wet = days.stream().filter(day -> day.weather().map(DayWeather::isWet).orElse(false)).count();
        if (wet > 0 && !hasRainPiece) {
            list.add(new Essential("UMBRELLA", "Umbrella", 1, "Rain or snow is likely on " + count(wet)));
        }
        if (wet > 0) {
            list.add(new Essential("DRY_BAG", "Plastic bag for wet clothes", 1, "Keeps the rest dry"));
        }
        long hot = days.stream().filter(day -> isBand(day, Band.HOT)).count();
        if (hot > 0) {
            list.add(new Essential("SUNSCREEN", "Sunscreen and a cap", 1, "It gets hot on " + count(hot)));
            list.add(new Essential("WATER_BOTTLE", "Water bottle", 1, "Hot days ahead"));
        }
        long cold = days.stream().filter(day -> isBand(day, Band.COLD)).count();
        if (cold > 0) {
            list.add(new Essential("THERMALS", "Thermals, gloves and a woollen cap", 1,
                    "It gets cold on " + count(cold)));
        }
        if (days.stream().anyMatch(day -> day.occasion() == Occasion.GYM)) {
            list.add(new Essential("TOWEL", "Quick-dry towel", 1, "For workout days"));
        }
        if (days.size() > MAX_SETS_BEFORE_WASH - 2) {
            list.add(new Essential("LAUNDRY_BAG", "Laundry bag and travel detergent", 1, "For a wash on the way"));
        }
        return List.copyOf(list);
    }

    private static List<String> tips(List<PackedGarment> clothes, Map<UUID, Integer> wears, int space, BagSize bag) {
        List<String> tips = new ArrayList<>();
        if (space > bag.capacity()) {
            tips.add("This is more than your bag holds. Pick a bigger bag, or give more days the same occasion so "
                    + "pieces can be re-worn.");
        }
        clothes.stream().filter(item -> !item.wornInTransit())
                .filter(item -> item.garment().category() == ClothingCategory.OUTERWEAR)
                .max(Comparator.comparingInt(item -> space(item.garment())))
                .ifPresent(item -> tips.add("Wear or carry your " + Stylist.lower(item.garment().label())
                        + " while travelling. It takes the most space."));
        clothes.stream().filter(item -> wears.get(item.garment().piece().id()) >= 3)
                .max(Comparator.comparingInt(item -> wears.get(item.garment().piece().id())))
                .ifPresent(item -> tips.add("Your " + Stylist.lower(item.garment().label()) + " works on "
                        + count(wears.get(item.garment().piece().id())) + ", so it earns its place."));
        return List.copyOf(tips);
    }

    /** What would improve the trip, once per idea across all days. */
    private static List<Gap> gaps(List<Garment> wardrobe, List<Day> days) {
        List<Gap> gaps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Day day : days) {
            List<ClothingCategory> missing = Stylist.missing(wardrobe, day.occasion());
            // A trip needs one good outfit per day, so only real gaps count, not "more variety".
            int enough = missing.isEmpty() ? Stylist.OPTIONS_PER_PAGE : 0;
            WardrobeGaps.find(wardrobe, StyleRequest.forOccasion(day.occasion()), day.weather(), missing, enough)
                    .stream().filter(gap -> seen.add(gap.title())).forEach(gaps::add);
        }
        return gaps.stream().limit(WardrobeGaps.MAX_GAPS).collect(Collectors.toUnmodifiableList());
    }

    private static boolean isBand(Day day, Band band) {
        return day.weather().map(weather -> weather.band() == band).orElse(false);
    }

    private static String count(long days) {
        return days == 1 ? "1 day" : days + " days";
    }
}
