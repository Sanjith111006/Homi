package com.homi.wardrobe.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** DATABASE.md §4.8 {@code weather_cities}: the city whose weather a user's outfits follow. */
@Entity
@Table(name = "weather_cities")
@EntityListeners(AuditingEntityListener.class)
public class WeatherCity {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(nullable = false)
    private String name;

    @Embedded
    private Place place;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WeatherCity() {
    }

    public WeatherCity(UUID userId, UUID householdId, String name, Place place) {
        this.userId = Objects.requireNonNull(userId);
        this.householdId = Objects.requireNonNull(householdId);
        this.name = Objects.requireNonNull(name);
        this.place = Objects.requireNonNull(place);
    }

    public String getName() {
        return name;
    }

    public Place getPlace() {
        return place;
    }
}
