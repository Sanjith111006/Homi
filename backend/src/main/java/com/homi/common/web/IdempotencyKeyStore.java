package com.homi.common.web;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Data access for DATABASE.md §4.12 {@code idempotency_keys}. Every statement is keyed by the user,
 * so one user's keys never affect another's. Plain SQL because the body is {@code jsonb}.
 */
@Component
class IdempotencyKeyStore {

    private final JdbcClient jdbc;

    IdempotencyKeyStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Inserts an in-progress claim; {@code false} if the key already exists for this user. */
    boolean insertClaim(UUID userId, UUID key, String endpoint, Instant now) {
        return jdbc.sql("""
                        INSERT INTO idempotency_keys (user_id, idempotency_key, endpoint, response_status, created_at)
                        VALUES (:userId, :key, :endpoint, :status, :now)
                        ON CONFLICT (user_id, idempotency_key) DO NOTHING""")
                .param("userId", userId).param("key", key).param("endpoint", endpoint)
                .param("status", IdempotencyDecision.IN_PROGRESS_STATUS).param("now", utc(now))
                .update() == 1;
    }

    Optional<Stored> find(UUID userId, UUID key) {
        return jdbc.sql("""
                        SELECT endpoint, response_status, response_body::text AS body, created_at
                        FROM idempotency_keys WHERE user_id = :userId AND idempotency_key = :key""")
                .param("userId", userId).param("key", key)
                .query((row, index) -> new Stored(row.getString("endpoint"), row.getInt("response_status"),
                        row.getString("body"), row.getObject("created_at", OffsetDateTime.class).toInstant()))
                .optional();
    }

    /**
     * Takes over an expired key or a stale claim. Matching on the old {@code created_at} means only
     * one of two racing retries succeeds.
     */
    boolean takeOver(UUID userId, UUID key, Instant previousCreatedAt, String endpoint, Instant now) {
        return jdbc.sql("""
                        UPDATE idempotency_keys
                        SET endpoint = :endpoint, response_status = :status, response_body = NULL, created_at = :now
                        WHERE user_id = :userId AND idempotency_key = :key AND created_at = :previous""")
                .param("userId", userId).param("key", key).param("endpoint", endpoint)
                .param("status", IdempotencyDecision.IN_PROGRESS_STATUS).param("now", utc(now))
                .param("previous", utc(previousCreatedAt))
                .update() == 1;
    }

    /** Stores the final response; runs in the action's transaction so both commit together. */
    void complete(UUID userId, UUID key, int status, String bodyJson) {
        jdbc.sql("""
                        UPDATE idempotency_keys SET response_status = :status, response_body = CAST(:body AS jsonb)
                        WHERE user_id = :userId AND idempotency_key = :key""")
                .param("userId", userId).param("key", key).param("status", status).param("body", bodyJson)
                .update();
    }

    /** Frees a claim whose request failed, so a retry runs the action again. */
    void release(UUID userId, UUID key) {
        jdbc.sql("""
                        DELETE FROM idempotency_keys
                        WHERE user_id = :userId AND idempotency_key = :key AND response_status = :status""")
                .param("userId", userId).param("key", key).param("status", IdempotencyDecision.IN_PROGRESS_STATUS)
                .update();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    record Stored(String endpoint, int status, String bodyJson, Instant createdAt) {
    }
}
