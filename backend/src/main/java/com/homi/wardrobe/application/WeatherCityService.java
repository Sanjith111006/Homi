package com.homi.wardrobe.application;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.wardrobe.application.StylistViews.CityView;
import com.homi.wardrobe.application.StylistViews.WeatherCityView;
import com.homi.wardrobe.domain.Place;
import com.homi.wardrobe.domain.WeatherCity;
import com.homi.wardrobe.persistence.WeatherCityRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The city whose weather a user's outfits follow (D4, ADR 0032). Chosen by the user, never located. */
@Service
public class WeatherCityService {

    private final WeatherCityRepository cities;
    private final WeatherProvider weather;

    WeatherCityService(WeatherCityRepository cities, WeatherProvider weather) {
        this.cities = cities;
        this.weather = weather;
    }

    public List<CityView> search(String name) {
        return weather.search(name.strip())
                .orElseThrow(() -> new HomiException(ErrorCode.SERVICE_UNAVAILABLE,
                        "City search isn't available right now."))
                .stream().map(city -> CityView.of(city.name(), city.place())).toList();
    }

    @Transactional(readOnly = true)
    public WeatherCityView get(UUID householdId, UUID userId) {
        return new WeatherCityView(cities.findByUserIdAndHouseholdId(userId, householdId)
                .map(city -> CityView.of(city.getName(), city.getPlace())).orElse(null));
    }

    @Transactional
    public WeatherCityView choose(UUID householdId, UUID userId, String name, Place place) {
        WeatherCity saved = cities.save(new WeatherCity(userId, householdId, name.strip(), place));
        return new WeatherCityView(CityView.of(saved.getName(), saved.getPlace()));
    }

    @Transactional
    public void clear(UUID householdId, UUID userId) {
        cities.findByUserIdAndHouseholdId(userId, householdId).ifPresent(cities::delete);
    }
}
