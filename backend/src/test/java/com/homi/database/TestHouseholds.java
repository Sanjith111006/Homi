package com.homi.database;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Creates a household with one owner for persistence tests (DATABASE.md §11.5: tests build their
 * own data). Person 2's household builders can replace this once {@code support/} exists.
 */
public final class TestHouseholds {

    private static final String INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private TestHouseholds() {
    }

    public record Created(UUID householdId, UUID userId) {
    }

    public static Created create(JdbcClient jdbc) {
        UUID household = UUID.randomUUID();
        UUID user = UUID.randomUUID();
        jdbc.sql("INSERT INTO households (id, name, invite_code) VALUES (?, 'Test household', ?)")
                .params(household, randomInviteCode())
                .update();
        jdbc.sql("INSERT INTO users (id, name, email, password_hash) VALUES (?, 'Test user', ?, 'not-a-real-hash')")
                .params(user, user + "@example.com")
                .update();
        jdbc.sql("INSERT INTO household_members (user_id, household_id, role, colour_index) VALUES (?, ?, 'OWNER', 1)")
                .params(user, household)
                .update();
        return new Created(household, user);
    }

    public static UUID systemIngredient(JdbcClient jdbc, String seedKey) {
        return jdbc.sql("SELECT id FROM ingredients WHERE seed_key = ?").param(seedKey).query(UUID.class).single();
    }

    private static String randomInviteCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append(INVITE_ALPHABET.charAt(ThreadLocalRandom.current().nextInt(INVITE_ALPHABET.length())));
        }
        return code.toString();
    }
}
