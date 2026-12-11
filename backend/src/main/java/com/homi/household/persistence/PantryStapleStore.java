package com.homi.household.persistence;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** DATABASE.md §4.2 {@code household_pantry_staples}, always scoped by household. */
@Component
public class PantryStapleStore {

    private final JdbcClient jdbc;

    PantryStapleStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Set<UUID> findIngredientIds(UUID householdId) {
        return new LinkedHashSet<>(jdbc.sql("""
                        SELECT ingredient_id FROM household_pantry_staples
                        WHERE household_id = :householdId ORDER BY created_at, ingredient_id""")
                .param("householdId", householdId)
                .query(UUID.class)
                .list());
    }

    /** Replaces the whole list in the caller's transaction (PUT semantics, API.md §2.3). */
    public void replace(UUID householdId, Collection<UUID> ingredientIds, Instant now) {
        jdbc.sql("DELETE FROM household_pantry_staples WHERE household_id = :householdId")
                .param("householdId", householdId)
                .update();
        for (UUID ingredientId : ingredientIds) {
            jdbc.sql("""
                            INSERT INTO household_pantry_staples (household_id, ingredient_id, created_at)
                            VALUES (:householdId, :ingredientId, :now)""")
                    .param("householdId", householdId)
                    .param("ingredientId", ingredientId)
                    .param("now", now.atOffset(ZoneOffset.UTC))
                    .update();
        }
    }
}
