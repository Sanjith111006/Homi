package com.homi.wardrobe.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * One day's weather, as the stylist uses it.
 *
 * @param feelsLikeC the daytime "feels like" temperature
 * @param rainChance 0–100; empty when only past weather is known
 */
public record DayWeather(LocalDate date, Condition condition, int minC, int maxC, int feelsLikeC,
                         Optional<Integer> rainChance, int windKph, Source source) {

    static final int HOT_FROM_C = 30;
    static final int WARM_FROM_C = 23;
    static final int MILD_FROM_C = 15;
    static final int RAIN_LIKELY_PERCENT = 50;

    public DayWeather {
        Objects.requireNonNull(date);
        Objects.requireNonNull(condition);
        Objects.requireNonNull(rainChance);
        Objects.requireNonNull(source);
    }

    public enum Condition {
        CLEAR, CLOUDY, FOG, RAIN, SNOW, STORM
    }

    /** {@code TYPICAL}: beyond the forecast, last year's weather on the same date. */
    public enum Source {
        FORECAST, TYPICAL
    }

    enum Band {
        HOT(0), WARM(0.4), MILD(1.4), COLD(2.8);

        /** The layering that suits the band, on the scale of {@link Stylist#warmthOf}. */
        final double idealWarmth;

        Band(double idealWarmth) {
            this.idealWarmth = idealWarmth;
        }
    }

    Band band() {
        if (feelsLikeC >= HOT_FROM_C) {
            return Band.HOT;
        }
        if (feelsLikeC >= WARM_FROM_C) {
            return Band.WARM;
        }
        return feelsLikeC >= MILD_FROM_C ? Band.MILD : Band.COLD;
    }

    public boolean isWet() {
        // The day's condition is its worst hour, so a known chance of rain says more than it does.
        return rainChance.map(chance -> chance >= RAIN_LIKELY_PERCENT).orElse(condition == Condition.RAIN
                || condition == Condition.STORM || condition == Condition.SNOW);
    }
}
