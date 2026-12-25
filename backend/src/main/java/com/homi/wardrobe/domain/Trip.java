package com.homi.wardrobe.domain;

import com.homi.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** DATABASE.md §4.8 {@code trips}: where, when and why; the itinerary itself is planned on request. */
@Entity
@Table(name = "trips")
@EntityListeners(AuditingEntityListener.class)
public class Trip extends AssignedIdEntity {

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "city_name", nullable = false, updatable = false)
    private String cityName;

    @Embedded
    private Place place;

    @Column(name = "starts_on", nullable = false, updatable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on", nullable = false, updatable = false)
    private LocalDate endsOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BagSize bag;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "day_occasions", nullable = false, columnDefinition = "text[]")
    private List<String> dayOccasions = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "packed_keys", nullable = false, columnDefinition = "text[]")
    private List<String> packedKeys = new ArrayList<>();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Trip() {
    }

    public Trip(UUID householdId, UUID userId, String cityName, Place place, LocalDate startsOn, LocalDate endsOn,
                BagSize bag, List<Occasion> dayOccasions) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.userId = Objects.requireNonNull(userId);
        this.cityName = Objects.requireNonNull(cityName);
        this.place = Objects.requireNonNull(place);
        this.startsOn = Objects.requireNonNull(startsOn);
        this.endsOn = Objects.requireNonNull(endsOn);
        changeBag(bag);
        changeDayOccasions(dayOccasions);
    }

    public void changeBag(BagSize newBag) {
        this.bag = Objects.requireNonNull(newBag);
    }

    public void changeDayOccasions(List<Occasion> occasions) {
        if (occasions.size() != dayCount()) {
            throw new IllegalArgumentException("One occasion per day is required");
        }
        this.dayOccasions = occasions.stream().map(Enum::name).collect(Collectors.toCollection(ArrayList::new));
    }

    public void changePackedKeys(Collection<String> keys) {
        this.packedKeys = keys.stream().distinct().sorted().collect(Collectors.toCollection(ArrayList::new));
    }

    public int dayCount() {
        return (int) (endsOn.toEpochDay() - startsOn.toEpochDay()) + 1;
    }

    public String getCityName() {
        return cityName;
    }

    public Place getPlace() {
        return place;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }

    public BagSize getBag() {
        return bag;
    }

    public List<Occasion> getDayOccasions() {
        return dayOccasions.stream().map(Occasion::valueOf).toList();
    }

    public List<String> getPackedKeys() {
        return List.copyOf(packedKeys);
    }
}
