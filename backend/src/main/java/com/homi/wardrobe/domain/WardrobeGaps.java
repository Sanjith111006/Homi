package com.homi.wardrobe.domain;

import com.homi.wardrobe.domain.DayWeather.Band;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * What the user could add to the catalogue to get better outfits (ADR 0032, extends FR-WARD-07):
 * first what is missing for any outfit, then what the weather and the request call for.
 */
public final class WardrobeGaps {

    static final int MAX_GAPS = 4;
    private static final Map<Occasion, Map<ClothingCategory, String>> IDEAS = new EnumMap<>(Occasion.class);

    static {
        idea(Occasion.COLLEGE_OFFICE, "a plain shirt or neat polo", "dark jeans or chinos", "clean sneakers or loafers");
        idea(Occasion.CASUAL, "a well-fitting T-shirt", "comfortable jeans", "everyday sneakers");
        idea(Occasion.PARTY, "a statement shirt or top", "dark, slim trousers", "dressy shoes or heels");
        idea(Occasion.FORMAL, "a crisp white or light blue shirt", "tailored trousers", "polished formal shoes");
        idea(Occasion.ETHNIC_FESTIVE, "a kurta or festive blouse", "churidar, palazzo or a plain dhoti",
                "juttis, mojaris or sandals");
        idea(Occasion.GYM, "a breathable sports T-shirt", "track pants or shorts", "running shoes");
    }

    private WardrobeGaps() {
    }

    /** @param title a short "what", e.g. "a rain jacket or umbrella"; {@code reason} says why it helps */
    public record Gap(ClothingCategory category, String title, String reason) {
    }

    public static List<Gap> find(Collection<Garment> wardrobe, StyleRequest request, Optional<DayWeather> weather,
                                 List<ClothingCategory> missingCategories, int optionCount) {
        List<Garment> usable = wardrobe.stream()
                .filter(garment -> garment.piece().occasions().contains(request.occasion())).toList();
        List<Gap> gaps = new ArrayList<>();
        String occasion = occasionWords(request.occasion());
        boolean needsSet = request.occasion() == Occasion.ETHNIC_FESTIVE
                && missingCategories.containsAll(List.of(ClothingCategory.TOP, ClothingCategory.BOTTOM));
        if (needsSet) {
            gaps.add(new Gap(ClothingCategory.KURTA_SET, "a kurta or kurti set", "You have no top or bottom for "
                    + occasion + ". A set covers both."));
        }
        for (ClothingCategory category : missingCategories) {
            if (needsSet && category != ClothingCategory.FOOTWEAR) {
                continue;
            }
            gaps.add(new Gap(category, idea(request.occasion(), category), "You have no "
                    + Stylist.words(category) + " for " + occasion + ", so no outfit can be made without one."));
        }
        if (missingCategories.isEmpty() && optionCount == 0) {
            gaps.add(new Gap(ClothingCategory.BOTTOM, "a neutral bottom, such as black, navy or beige",
                    "The colours you have for " + occasion + " clash. A neutral goes with all of them."));
        }
        weather.ifPresent(value -> addWeatherGaps(gaps, usable, value));
        request.colour().filter(colour -> none(usable, garment -> garment.colour() == colour))
                .ifPresent(colour -> gaps.add(new Gap(ClothingCategory.TOP, "something in " + Stylist.words(colour),
                        "You asked for " + Stylist.words(colour) + ", but nothing for " + occasion + " has it.")));
        if (request.wants(StylePriority.STAND_OUT) && none(usable, garment ->
                !ColourCompatibility.isNeutral(garment.colour()) || garment.isPatterned())) {
            gaps.add(new Gap(ClothingCategory.TOP, "a bright or patterned top",
                    "Everything you have for " + occasion + " is a plain neutral."));
        }
        if (missingCategories.isEmpty() && optionCount > 0 && optionCount < Stylist.OPTIONS_PER_PAGE) {
            ClothingCategory fewest = fewest(usable);
            gaps.add(new Gap(fewest, "another " + Stylist.words(fewest) + ", such as " + idea(request.occasion(), fewest),
                    "One more would give you new combinations for " + occasion + "."));
        }
        return gaps.stream().limit(MAX_GAPS).toList();
    }

    private static void addWeatherGaps(List<Gap> gaps, List<Garment> usable, DayWeather weather) {
        if (weather.isWet() && none(usable, Garment::rainReady)) {
            gaps.add(new Gap(ClothingCategory.OUTERWEAR, "a rain jacket, or an umbrella as an accessory",
                    "Rain is likely and nothing you have for this occasion is rain-ready."));
        }
        if (weather.band() == Band.COLD && none(usable, garment -> garment.warmth() == Warmth.WARM
                && garment.category() == ClothingCategory.OUTERWEAR)) {
            gaps.add(new Gap(ClothingCategory.OUTERWEAR, "a warm coat, sweater or padded jacket",
                    "It feels like " + weather.feelsLikeC() + "°C and you have no warm layer for this occasion."));
        }
        if ((weather.band() == Band.HOT || weather.band() == Band.WARM) && none(usable, garment ->
                garment.warmth() == Warmth.LIGHT && (garment.category() == ClothingCategory.TOP
                        || garment.category().isOnePiece()))) {
            gaps.add(new Gap(ClothingCategory.TOP, "a light cotton or linen top",
                    "It feels like " + weather.feelsLikeC() + "°C and you have no light top for this occasion."));
        }
    }

    private static ClothingCategory fewest(List<Garment> usable) {
        ClothingCategory fewest = ClothingCategory.TOP;
        long least = Long.MAX_VALUE;
        for (ClothingCategory category : List.of(ClothingCategory.TOP, ClothingCategory.BOTTOM,
                ClothingCategory.FOOTWEAR)) {
            long count = usable.stream().filter(garment -> garment.category() == category).count();
            if (count < least) {
                least = count;
                fewest = category;
            }
        }
        return fewest;
    }

    private static boolean none(List<Garment> garments, Predicate<Garment> test) {
        return garments.stream().noneMatch(test);
    }

    private static void idea(Occasion occasion, String top, String bottom, String footwear) {
        IDEAS.put(occasion, Map.of(ClothingCategory.TOP, top, ClothingCategory.BOTTOM, bottom,
                ClothingCategory.FOOTWEAR, footwear));
    }

    private static String idea(Occasion occasion, ClothingCategory category) {
        return IDEAS.get(occasion).get(category);
    }

    private static String occasionWords(Occasion occasion) {
        return switch (occasion) {
            case COLLEGE_OFFICE -> "college or office";
            case CASUAL -> "casual days";
            case PARTY -> "parties";
            case FORMAL -> "formal events";
            case ETHNIC_FESTIVE -> "festive events";
            case GYM -> "the gym";
        };
    }
}
