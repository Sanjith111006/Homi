package com.homi.common.web;

import jakarta.annotation.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Response of endpoints that can trigger intelligence rules (API.md §7.2): the primary resource
 * plus linked changes (with undo), suggestions and non-fatal warnings.
 */
public record ActionResult<T>(T data, @Nullable LinkedChanges linkedChanges, List<Suggestion> suggestions,
                              List<Warning> warnings) {

    public static <T> ActionResult<T> of(T data) {
        return new ActionResult<>(data, null, List.of(), List.of());
    }

    /** Changes made in other modules by rules, undoable as one batch until {@code undoExpiresAt}. */
    public record LinkedChanges(UUID actionBatchId, Instant undoExpiresAt, List<Change> changes) {
    }

    /**
     * @param module  {@code TASKS}, {@code PANTRY}, {@code RECIPES}, {@code SHOPPING} or {@code WARDROBE}
     * @param kind    {@code CREATED}, {@code UPDATED} or {@code DELETED}
     * @param summary user-facing sentence, at most 200 characters
     */
    @Schema(name = "LinkedChange")
    public record Change(String module, String kind, String summary, UUID targetId, @Nullable String targetPath) {
    }

    /** A follow-up needing confirmation; {@code acceptAction} is the exact request to send if accepted. */
    public record Suggestion(String type, String message, Map<String, Object> acceptAction) {
    }

    /** {@code PUSH_UNAVAILABLE}, {@code IMAGE_UPLOAD_FAILED}, {@code WEATHER_UNAVAILABLE} or {@code UNIT_NEEDS_CHECK}. */
    public record Warning(String code, String message) {
    }
}
