package com.homi.wardrobe.persistence;

import com.homi.wardrobe.domain.WeatherCity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeatherCityRepository extends JpaRepository<WeatherCity, UUID> {

    Optional<WeatherCity> findByUserIdAndHouseholdId(UUID userId, UUID householdId);

    List<WeatherCity> findByHouseholdIdAndUserId(UUID householdId, UUID userId);
}
