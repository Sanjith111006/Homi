package com.homi.pantry.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.homi.pantry.domain.PantryItem;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PantryItemRepository extends JpaRepository<PantryItem, UUID> {

    Optional<PantryItem> findByIdAndHouseholdId(UUID id, UUID householdId);

    List<PantryItem> findByHouseholdId(UUID householdId);

    Optional<PantryItem> findByHouseholdIdAndIngredientId(UUID householdId, UUID ingredientId);

    List<PantryItem> findByHouseholdIdAndIngredientIdIn(UUID householdId, Collection<UUID> ingredientIds);

    /**
     * Loads and locks the item until the transaction ends. Every quantity change locks its item
     * first, so concurrent changes to one item run one after the other and none is lost
     * (delta model, ARCHITECTURE.md §5.3).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PantryItem p where p.id = :id and p.householdId = :householdId")
    Optional<PantryItem> lockById(@Param("id") UUID id, @Param("householdId") UUID householdId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PantryItem p where p.householdId = :householdId and p.ingredientId = :ingredientId")
    Optional<PantryItem> lockByIngredient(@Param("householdId") UUID householdId,
            @Param("ingredientId") UUID ingredientId);
}
