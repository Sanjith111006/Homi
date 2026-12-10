package com.homi.common.error;

/** {@code 409}: state conflict such as {@code STALE_VERSION} or {@code INVALID_STATE}. */
public class ConflictException extends HomiException {

    private final transient Object current;

    public ConflictException(ErrorCode code) {
        this(code, null, null);
    }

    public ConflictException(ErrorCode code, String detail) {
        this(code, detail, null);
    }

    private ConflictException(ErrorCode code, String detail, Object current) {
        super(code, detail);
        this.current = current;
    }

    /** Optimistic-lock conflict carrying the latest resource for the client (API.md §2.6). */
    public static ConflictException staleVersion(Object current) {
        return new ConflictException(ErrorCode.STALE_VERSION, null, current);
    }

    @Override
    public Object current() {
        return current;
    }
}
