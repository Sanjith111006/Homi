package com.homi.pantry.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.homi.pantry.domain.PantryItem;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PantryItemRepository extends JpaRepository<PantryItem, UUID> {

    Optional<PantryItem> findByIdAndHouseholdId(UUID id, UUID householdId);

    List<PantryItem> findByHouseholdId(UUID householdId);

    Optional<PantryItem> findByHouseholdIdAndIngredientId(UUID householdId, UUID ingredientId);

    List<PantryItem> findByHouseholdIdAndIngredientIdIn(UUID householdId, Collection<UUID> ingredientIds);
}
