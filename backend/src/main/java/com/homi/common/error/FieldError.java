package com.homi.common.error;

/**
 * One invalid field in a {@code VALIDATION_FAILED} response (API.md §5.2, §5.3).
 *
 * @param field path such as {@code steps[2].title}
 * @param code  field error code from API.md §5.3, e.g. {@code TOO_LONG}
 */
public record FieldError(String field, String code, String message) {
}
