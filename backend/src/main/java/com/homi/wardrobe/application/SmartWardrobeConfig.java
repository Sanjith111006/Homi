package com.homi.wardrobe.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.wardrobe.domain.DayWeather;
import com.homi.wardrobe.domain.Place;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Chooses the vision and weather adapters (ADR 0032). Either can be off; the wardrobe works without them. */
@Configuration
class SmartWardrobeConfig {

    private static final Duration WEATHER_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration VISION_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration VISION_TIMEOUT = Duration.ofSeconds(30);
    private static final String DEFAULT_MODEL = "claude-opus-5-6";
    private static final String DEFAULT_FORECAST_URL = "https://api.open-meteo.com";
    private static final Logger log = LoggerFactory.getLogger(SmartWardrobeConfig.class);

    @Bean
    GarmentAnalyzer garmentAnalyzer(@Value("${homi.ai.enabled:false}") boolean enabled,
                                    @Value("${homi.ai.api-key:}") String apiKey,
                                    @Value("${homi.ai.model:}") String model,
                                    @Value("${homi.ai.base-url:}") String baseUrl, ObjectMapper json) {
        if (!enabled || apiKey.isBlank()) {
            log.info("AI photo tagging is off: clothes are tagged from the photo's colours");
            return (category, type, photo, format) -> Optional.empty();
        }
        return new ClaudeGarmentAnalyzer(RestClient.builder().baseUrl(baseUrl)
                .requestFactory(requests(VISION_CONNECT_TIMEOUT, VISION_TIMEOUT)), json, apiKey, orDefault(model, DEFAULT_MODEL));
    }

    /** A variable that is present but empty, as in a copied .env.example, means "use the default". */
    private static String orDefault(String value, String fallback) {
        return value.isBlank() ? fallback : value.strip();
    }

    @Bean
    WeatherProvider weatherProvider(@Value("${homi.weather.enabled:false}") boolean enabled,
                                    @Value("${homi.weather.base-url:}") String forecastUrl,
                                    @Value("${homi.weather.archive-url:}") String archiveUrl,
                                    @Value("${homi.weather.geocoding-url:}") String geocodingUrl, Clock clock) {
        if (!enabled) {
            log.info("WEATHER_ENABLED is false: outfits are suggested without weather");
            return new NoWeather();
        }
        return new OpenMeteoWeatherProvider(
                RestClient.builder().requestFactory(requests(WEATHER_TIMEOUT, WEATHER_TIMEOUT)).build(),
                new OpenMeteoWeatherProvider.Urls(orDefault(forecastUrl, DEFAULT_FORECAST_URL), archiveUrl, geocodingUrl), clock);
    }

    private static SimpleClientHttpRequestFactory requests(Duration connect, Duration read) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connect);
        factory.setReadTimeout(read);
        return factory;
    }

    private static final class NoWeather implements WeatherProvider {

        @Override
        public Map<LocalDate, DayWeather> daily(Place place, LocalDate from, LocalDate to) {
            return Map.of();
        }

        @Override
        public Optional<List<City>> search(String name) {
            return Optional.empty();
        }
    }
}
