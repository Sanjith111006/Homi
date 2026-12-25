package com.homi.wardrobe.application;

import com.homi.wardrobe.domain.DayWeather;
import com.homi.wardrobe.domain.Place;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Port for weather and city search (ARCHITECTURE.md §11.1, D4 / ADR 0032). Never called in a transaction. */
interface WeatherProvider {

    /** The days that could be found; the map is empty when the service is off or fails (INT-03). */
    Map<LocalDate, DayWeather> daily(Place place, LocalDate from, LocalDate to);

    /** Empty when the service is off or fails; an empty list when no city has that name. */
    Optional<List<City>> search(String name);

    record City(String name, Place place) {
    }
}
