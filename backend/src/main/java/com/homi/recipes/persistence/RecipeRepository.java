package com.homi.recipes.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.homi.recipes.domain.Recipe;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** System recipes plus each household's own. A household never sees another household's recipes. */
public interface RecipeRepository extends JpaRepository<Recipe, UUID> {

    @Query("""
            select r from Recipe r
            where r.id = :id and (r.householdId is null or r.householdId = :householdId)""")
    Optional<Recipe> findVisible(@Param("id") UUID id, @Param("householdId") UUID householdId);

    /** A household's own recipe, the only kind it may edit or delete. */
    Optional<Recipe> findByIdAndHouseholdId(UUID id, UUID householdId);

    /** Stored photos of a household's own recipes, to delete them with the household. */
    @Query("select r.imagePublicId from Recipe r where r.householdId = :householdId and r.imagePublicId is not null")
    List<String> findImagePublicIds(@Param("householdId") UUID householdId);

    /** Every visible recipe with its ingredient lines, in one query (for matching, FR-COOK-05). */
    @Query("""
            select distinct r from Recipe r left join fetch r.ingredients
            where r.householdId is null or r.householdId = :householdId""")
    List<Recipe> findAllVisibleWithIngredients(@Param("householdId") UUID householdId);
}
