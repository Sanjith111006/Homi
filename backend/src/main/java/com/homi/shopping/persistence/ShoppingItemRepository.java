package com.homi.shopping.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.homi.shopping.domain.ShoppingItem;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShoppingItemRepository extends JpaRepository<ShoppingItem, UUID> {

    Optional<ShoppingItem> findByIdAndHouseholdId(UUID id, UUID householdId);

    /** Open items with their sources, oldest first. */
    @Query("""
            select distinct s from ShoppingItem s left join fetch s.sources
            where s.householdId = :householdId and s.bought = false
            order by s.createdAt""")
    List<ShoppingItem> findOpenWithSources(@Param("householdId") UUID householdId);

    /** The open line a new request for this ingredient merges into (uq_shopping_items__open_ingredient). */
    Optional<ShoppingItem> findByHouseholdIdAndIngredientIdAndBoughtFalse(UUID householdId, UUID ingredientId);

    /** The open free-text line with this name, ignoring case (uq_shopping_items__open_custom_name). */
    @Query("""
            select s from ShoppingItem s
            where s.householdId = :householdId and s.bought = false and lower(s.customName) = lower(:name)""")
    Optional<ShoppingItem> findOpenByCustomName(@Param("householdId") UUID householdId, @Param("name") String name);

    /** Ticked items; Done shopping moves them to the pantry and deletes them (FR-SHOP-04). */
    List<ShoppingItem> findByHouseholdIdAndBoughtTrue(UUID householdId);

    long countByHouseholdIdAndBoughtFalse(UUID householdId);

    /** Whether a rule already contributed with this key (idempotent rules, API.md §9.1). */
    @Query("select count(src) > 0 from ShoppingItemSource src where src.sourceKey = :sourceKey")
    boolean existsSourceKey(@Param("sourceKey") String sourceKey);
}
