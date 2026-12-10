package com.homi.common.error;

import java.util.List;
import java.util.Objects;

/**
 * Base of every typed business exception (ARCHITECTURE.md §14.1). The global handler turns it
 * into a Problem Details response; the detail must always be safe to show the user.
 */
public abstract class HomiException extends RuntimeException {

    private final ErrorCode code;

    protected HomiException(ErrorCode code, String detail) {
        super(detail == null ? code.defaultDetail() : detail);
        this.code = Objects.requireNonNull(code);
    }

    public ErrorCode code() {
        return code;
    }

    public String detail() {
        return getMessage();
    }

    public List<FieldError> fieldErrors() {
        return List.of();
    }

    /** Seconds until the client may retry, for {@code 429} and {@code ACCOUNT_LOCKED}. */
    public Long retryAfterSeconds() {
        return null;
    }

    /** Current resource for {@code STALE_VERSION} responses (API.md §2.6). */
    public Object current() {
        return null;
    }
}
