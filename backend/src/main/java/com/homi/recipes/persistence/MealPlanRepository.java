package com.homi.recipes.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.homi.recipes.domain.MealPlan;
import com.homi.recipes.domain.MealPlanStatus;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MealPlanRepository extends JpaRepository<MealPlan, UUID> {

    Optional<MealPlan> findByIdAndHouseholdId(UUID id, UUID householdId);

    List<MealPlan> findByHouseholdIdAndIdIn(UUID householdId, java.util.Collection<UUID> ids);

    List<MealPlan> findByHouseholdIdAndRecipeIdAndStatus(UUID householdId, UUID recipeId, MealPlanStatus status);

    /** Served by {@code ix_meal_plans__household_id_planned_date}. */
    List<MealPlan> findByHouseholdIdAndPlannedDateBetweenOrderByPlannedDateAscPlannedTimeAsc(UUID householdId,
            LocalDate from, LocalDate to);

    List<MealPlan> findByHouseholdIdAndStatusAndPlannedDateBetweenOrderByPlannedDateAscPlannedTimeAsc(UUID householdId,
            MealPlanStatus status, LocalDate from, LocalDate to);
}
