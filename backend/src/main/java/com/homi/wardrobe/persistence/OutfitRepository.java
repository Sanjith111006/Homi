package com.homi.wardrobe.persistence;

import com.homi.wardrobe.domain.Outfit;
import com.homi.wardrobe.domain.Occasion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutfitRepository extends JpaRepository<Outfit, UUID> {

    /** Saved outfits, newest first; served by {@code ix_outfits__user_id}. */
    Page<Outfit> findByHouseholdIdAndUserIdAndSavedTrueOrderByCreatedAtDescIdAsc(UUID householdId, UUID userId,
                                                                                  Pageable pageable);

    Optional<Outfit> findByIdAndHouseholdIdAndUserId(UUID id, UUID householdId, UUID userId);

    Optional<Outfit> findByIdAndHouseholdId(UUID id, UUID householdId);

    /** Candidates for "same set of items": the caller compares the item sets. */
    List<Outfit> findByHouseholdIdAndUserIdAndOccasion(UUID householdId, UUID userId, Occasion occasion);

    @Query("select distinct o from Outfit o join o.itemIds item "
            + "where o.householdId = :householdId and o.userId = :userId and item = :itemId")
    List<Outfit> findContainingItem(@Param("householdId") UUID householdId, @Param("userId") UUID userId,
                                    @Param("itemId") UUID itemId);

    List<Outfit> findByHouseholdIdAndUserId(UUID householdId, UUID userId);
}
