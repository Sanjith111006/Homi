package com.homi.wardrobe.persistence;

import com.homi.wardrobe.domain.ClothingItem;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every query is scoped by household and user: wardrobes are private (API.md §8.9, SELF). */
public interface ClothingItemRepository extends JpaRepository<ClothingItem, UUID> {

    /** Newest first. A wardrobe is small enough to filter and page in memory. */
    List<ClothingItem> findByHouseholdIdAndUserIdOrderByCreatedAtDescIdAsc(UUID householdId, UUID userId);

    Optional<ClothingItem> findByIdAndHouseholdIdAndUserId(UUID id, UUID householdId, UUID userId);

    List<ClothingItem> findByHouseholdIdAndUserIdAndIdIn(UUID householdId, UUID userId, Collection<UUID> ids);

    /** For undo, which may be run by the household Owner on behalf of the wearer. */
    List<ClothingItem> findByHouseholdIdAndIdIn(UUID householdId, Collection<UUID> ids);

    List<ClothingItem> findByHouseholdIdAndUserId(UUID householdId, UUID userId);
}
