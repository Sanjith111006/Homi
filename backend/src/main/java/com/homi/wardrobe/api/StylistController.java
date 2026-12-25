package com.homi.wardrobe.api;

import com.homi.common.security.HouseholdContext;
import com.homi.common.web.ActionResult;
import com.homi.household.application.HouseholdTime;
import com.homi.wardrobe.application.StylistService;
import com.homi.wardrobe.application.StylistService.Wish;
import com.homi.wardrobe.application.StylistViews.CityView;
import com.homi.wardrobe.application.StylistViews.GapView;
import com.homi.wardrobe.application.StylistViews.OptionView;
import com.homi.wardrobe.application.StylistViews.OptionsView;
import com.homi.wardrobe.application.StylistViews.UnderstoodView;
import com.homi.wardrobe.application.StylistViews.WeatherCityView;
import com.homi.wardrobe.application.StylistViews.WeatherView;
import com.homi.wardrobe.application.WeatherCityService;
import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingColour;
import com.homi.wardrobe.domain.Occasion;
import com.homi.wardrobe.domain.Place;
import com.homi.wardrobe.domain.StylePriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API.md §8.9: weather-aware outfit options and the city they use (ADR 0032). SELF, like the rest
 * of the wardrobe. The searches are POST so what a user types never lands in a URL or access log.
 */
@RestController
@RequestMapping("/api/v1")
class StylistController {

    static final int MAX_PAGE = 20;
    static final String WEATHER_UNAVAILABLE = "WEATHER_UNAVAILABLE";

    private final StylistService stylist;
    private final WeatherCityService cities;
    private final HouseholdTime time;

    StylistController(StylistService stylist, WeatherCityService cities, HouseholdTime time) {
        this.stylist = stylist;
        this.cities = cities;
        this.time = time;
    }

    @PostMapping("/outfits/options")
    OutfitOptionsResponse options(HouseholdContext context, @Valid @RequestBody OutfitOptionsRequest request) {
        OptionsView view = stylist.options(context.requireHouseholdId(), context.userId(),
                new Wish(request.text(), request.occasion(), request.date(), request.priorities(), request.colour(),
                        request.shuffle() == null ? 0 : request.shuffle()),
                time.today(context.requireHouseholdId()));
        List<ActionResult.Warning> warnings = view.city() != null && view.weather() == null
                ? List.of(new ActionResult.Warning(WEATHER_UNAVAILABLE,
                        "We couldn't get the weather, so these options don't take it into account."))
                : List.of();
        return new OutfitOptionsResponse(view.understood(), view.city(), view.weather(), view.options(),
                view.missingCategories(), view.gaps(), warnings);
    }

    @GetMapping("/wardrobe/weather-city")
    WeatherCityView weatherCity(HouseholdContext context) {
        return cities.get(context.requireHouseholdId(), context.userId());
    }

    @PutMapping("/wardrobe/weather-city")
    WeatherCityView chooseWeatherCity(HouseholdContext context, @Valid @RequestBody CityRequest request) {
        return cities.choose(context.requireHouseholdId(), context.userId(), request.name(), request.place());
    }

    @DeleteMapping("/wardrobe/weather-city")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void clearWeatherCity(HouseholdContext context) {
        cities.clear(context.requireHouseholdId(), context.userId());
    }

    @PostMapping("/wardrobe/cities/search")
    List<CityView> searchCities(HouseholdContext context, @Valid @RequestBody CitySearchRequest request) {
        context.requireHouseholdId();
        return cities.search(request.name());
    }

    /** Every field is optional; what is picked wins over what {@code text} says. */
    record OutfitOptionsRequest(@Nullable @Size(max = 200) String text, @Nullable Occasion occasion,
                                @Nullable LocalDate date, @Nullable @Size(max = 6) Set<StylePriority> priorities,
                                @Nullable ClothingColour colour, @Nullable @Min(0) @Max(MAX_PAGE) Integer shuffle) {
    }

    record CitySearchRequest(@NotBlank @Size(min = 2, max = 100) String name) {
    }

    /** One of the cities returned by the search. */
    record CityRequest(@NotBlank @Size(max = Place.MAX_NAME_LENGTH) String name,
                       @Nullable @Size(max = Place.MAX_REGION_LENGTH) String region,
                       @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
                       @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude) {

        Place place() {
            return new Place(region, latitude, longitude);
        }
    }

    @Schema(name = "OutfitOptionsResponse")
    record OutfitOptionsResponse(UnderstoodView understood, @Nullable CityView city, @Nullable WeatherView weather,
                                 List<OptionView> options, List<ClothingCategory> missingCategories,
                                 List<GapView> gaps, List<ActionResult.Warning> warnings) {
    }
}
