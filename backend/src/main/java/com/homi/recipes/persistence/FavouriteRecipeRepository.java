package com.homi.recipes.persistence;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Personal favourites (US-45, {@code favourite_recipes}). A plain join table, so plain SQL. */
@Repository
public class FavouriteRecipeRepository {

    private final JdbcClient jdbc;

    FavouriteRecipeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Idempotent: marking a favourite twice is fine. */
    public void add(UUID userId, UUID recipeId) {
        jdbc.sql("INSERT INTO favourite_recipes (user_id, recipe_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(userId, recipeId)
                .update();
    }

    public void remove(UUID userId, UUID recipeId) {
        jdbc.sql("DELETE FROM favourite_recipes WHERE user_id = ? AND recipe_id = ?").params(userId, recipeId).update();
    }

    public Set<UUID> recipeIdsFor(UUID userId) {
        return new HashSet<>(jdbc.sql("SELECT recipe_id FROM favourite_recipes WHERE user_id = ?")
                .param(userId)
                .query(UUID.class)
                .list());
    }
}
