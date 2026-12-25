package com.homi.wardrobe.persistence;

import com.homi.wardrobe.domain.Trip;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every query is scoped by household and user: trips are private (API.md §8.9, SELF). */
public interface TripRepository extends JpaRepository<Trip, UUID> {

    List<Trip> findByHouseholdIdAndUserIdOrderByStartsOnDescIdAsc(UUID householdId, UUID userId);

    Optional<Trip> findByIdAndHouseholdIdAndUserId(UUID id, UUID householdId, UUID userId);

    long countByHouseholdIdAndUserId(UUID householdId, UUID userId);
}
