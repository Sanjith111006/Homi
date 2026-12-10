package com.homi.pantry.persistence;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.homi.pantry.domain.PantryBatch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PantryBatchRepository extends JpaRepository<PantryBatch, UUID> {

    /** Earliest expiry first, batches without expiry last (FR-PAN-07). */
    @Query("""
            select b from PantryBatch b
            where b.householdId = :householdId and b.pantryItemId = :pantryItemId
            order by b.expiryDate asc nulls last""")
    List<PantryBatch> findForItem(@Param("householdId") UUID householdId, @Param("pantryItemId") UUID pantryItemId);

    @Query("""
            select b from PantryBatch b
            where b.householdId = :householdId and b.pantryItemId in :pantryItemIds
            order by b.expiryDate asc nulls last""")
    List<PantryBatch> findForItems(@Param("householdId") UUID householdId,
            @Param("pantryItemIds") Collection<UUID> pantryItemIds);

    List<PantryBatch> findByHouseholdId(UUID householdId);

    Optional<PantryBatch> findByIdAndHouseholdId(UUID id, UUID householdId);

    /** The batch that new stock with this expiry date merges into (FR-PAN-04). */
    default Optional<PantryBatch> findForMerge(UUID householdId, UUID pantryItemId, LocalDate expiryDate) {
        return expiryDate == null
                ? findByHouseholdIdAndPantryItemIdAndExpiryDateIsNull(householdId, pantryItemId)
                : findByHouseholdIdAndPantryItemIdAndExpiryDate(householdId, pantryItemId, expiryDate);
    }

    Optional<PantryBatch> findByHouseholdIdAndPantryItemIdAndExpiryDate(UUID householdId, UUID pantryItemId,
            LocalDate expiryDate);

    Optional<PantryBatch> findByHouseholdIdAndPantryItemIdAndExpiryDateIsNull(UUID householdId, UUID pantryItemId);

    /** Batches with stock expiring between {@code from} and {@code until}, inclusive, soonest first. */
    @Query("""
            select b from PantryBatch b
            where b.householdId = :householdId and b.quantity > 0
              and b.expiryDate between :from and :until
            order by b.expiryDate asc""")
    List<PantryBatch> findExpiring(@Param("householdId") UUID householdId, @Param("from") LocalDate from,
            @Param("until") LocalDate until);
}
