package com.homi.recipes.persistence;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.homi.recipes.application.HouseholdStaples;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * TEMPORARY: reads {@code household_pantry_staples} directly. Replace with an adapter over
 * Person 2's {@code HouseholdDirectory} once it exists, and delete this class.
 */
@Component
class JdbcHouseholdStaples implements HouseholdStaples {

    private final JdbcClient jdbc;

    JdbcHouseholdStaples(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<UUID> stapleIngredientIds(UUID householdId) {
        return new HashSet<>(jdbc.sql("SELECT ingredient_id FROM household_pantry_staples WHERE household_id = ?")
                .param(householdId)
                .query(UUID.class)
                .list());
    }
}
