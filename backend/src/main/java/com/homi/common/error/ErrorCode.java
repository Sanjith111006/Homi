package com.homi.common.error;

import org.springframework.http.HttpStatus;

/**
 * The one catalogue of API error codes (API.md §5.4). Each code maps to exactly one HTTP status
 * and a default user-safe message. Frontend messages are mapped from {@link #name()}.
 */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Some fields are not valid."),
    IDEMPOTENCY_KEY_REQUIRED(HttpStatus.BAD_REQUEST, "This action needs an Idempotency-Key header."),
    UNIT_INCOMPATIBLE(HttpStatus.BAD_REQUEST, "These units cannot be converted."),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Please log in to continue."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Your session has expired."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."),
    REFRESH_INVALID(HttpStatus.UNAUTHORIZED, "Your session has ended. Please log in again."),
    RESET_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "This reset link is invalid or has expired."),
    HOUSEHOLD_REQUIRED(HttpStatus.FORBIDDEN, "Create or join a household first."),
    OWNER_ONLY(HttpStatus.FORBIDDEN, "Only the household Owner can do this."),
    FORBIDDEN_ACTION(HttpStatus.FORBIDDEN, "You don't have permission to do this."),
    SYSTEM_RECIPE_READ_ONLY(HttpStatus.FORBIDDEN, "Built-in recipes cannot be changed."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "This item no longer exists."),
    INVITE_CODE_INVALID(HttpStatus.NOT_FOUND, "That invite code isn't valid."),
    ALREADY_IN_HOUSEHOLD(HttpStatus.CONFLICT, "You already belong to a household."),
    HOUSEHOLD_FULL(HttpStatus.CONFLICT, "This household already has 10 members."),
    OWNER_CANNOT_LEAVE(HttpStatus.CONFLICT, "Transfer ownership before leaving the household."),
    OWNER_MUST_TRANSFER(HttpStatus.CONFLICT, "Transfer ownership before deleting your account."),
    CONFIRMATION_MISMATCH(HttpStatus.CONFLICT, "The name you typed doesn't match."),
    EMAIL_TAKEN(HttpStatus.CONFLICT, "An account with this email already exists."),
    STALE_VERSION(HttpStatus.CONFLICT, "This was changed by someone else. Review the latest version."),
    STEP_LOCKED(HttpStatus.CONFLICT, "Finish the previous step first."),
    INVALID_STATE(HttpStatus.CONFLICT, "This action isn't possible right now."),
    UNDO_EXPIRED(HttpStatus.CONFLICT, "This can no longer be undone."),
    UNDO_CONFLICT(HttpStatus.CONFLICT, "Things changed since then, so this can't be undone."),
    DUPLICATE(HttpStatus.CONFLICT, "This already exists."),
    IN_USE(HttpStatus.CONFLICT, "This is in use and can't be deleted."),
    REQUEST_IN_PROGRESS(HttpStatus.CONFLICT, "This request is still being processed."),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "The file is larger than 5 MB."),
    UNSUPPORTED_FILE_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Use a JPG, PNG or WEBP image."),
    IDEMPOTENCY_KEY_REUSED(HttpStatus.UNPROCESSABLE_ENTITY, "This Idempotency-Key was already used for another action."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "Too many attempts. Try again in 15 minutes."),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Please wait a moment."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again."),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "HOMI is temporarily unavailable. Please try again.");

    private final HttpStatus status;
    private final String defaultDetail;

    ErrorCode(HttpStatus status, String defaultDetail) {
        this.status = status;
        this.defaultDetail = defaultDetail;
    }

    public HttpStatus status() {
        return status;
    }

    public String defaultDetail() {
        return defaultDetail;
    }

    /** Stable type URI, e.g. {@code https://homi.app/errors/step-locked} (API.md §5.2). */
    public String typeUri() {
        return "https://homi.app/errors/" + name().toLowerCase().replace('_', '-');
    }
}
