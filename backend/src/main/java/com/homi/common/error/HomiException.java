package com.homi.common.error;

import java.util.List;
import java.util.Objects;

/**
 * Base of every typed business exception (ARCHITECTURE.md §14.1). The global handler turns it
 * into a Problem Details response; the detail must always be safe to show the user.
 *
 * <p>Can be thrown directly with any {@link ErrorCode}, or through the typed subclasses
 * ({@link NotFoundException}, {@link ConflictException}, …) when they carry extra fields.
 */
public class HomiException extends RuntimeException {

    private final ErrorCode code;
    private final transient Object current;

    public HomiException(ErrorCode code, String detail) {
        this(code, detail, null);
    }

    /**
     * @param current the current resource for the client, e.g. for {@code STALE_VERSION} or a
     *                {@code DUPLICATE} that names the existing item (API.md §5.2)
     */
    public HomiException(ErrorCode code, String detail, Object current) {
        super(detail == null ? code.defaultDetail() : detail);
        this.code = Objects.requireNonNull(code);
        this.current = current;
    }

    /**
     * {@code 404 NOT_FOUND} with the generic message. {@code what} is for readability at the call
     * site only: it is never sent, so a response cannot reveal what exists (API.md §4.1).
     */
    public static HomiException notFound(String what) {
        return new HomiException(ErrorCode.NOT_FOUND, null);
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

    /** Current resource for {@code STALE_VERSION} and similar responses (API.md §2.6). */
    public Object current() {
        return current;
    }
}
