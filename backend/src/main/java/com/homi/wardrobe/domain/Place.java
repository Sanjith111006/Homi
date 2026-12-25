package com.homi.wardrobe.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Objects;
import java.util.Optional;

/** A city picked from search results: never a GPS position (PRD §11.3). */
@Embeddable
public class Place {

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_REGION_LENGTH = 150;

    private String region;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    protected Place() {
    }

    public Place(String region, double latitude, double longitude) {
        this.region = region;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** "Himachal Pradesh, India", to tell apart cities with the same name. */
    public Optional<String> region() {
        return Optional.ofNullable(region);
    }

    public double latitude() {
        return latitude;
    }

    public double longitude() {
        return longitude;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Place place && Objects.equals(region, place.region)
                && latitude == place.latitude && longitude == place.longitude;
    }

    @Override
    public int hashCode() {
        return Objects.hash(region, latitude, longitude);
    }
}
