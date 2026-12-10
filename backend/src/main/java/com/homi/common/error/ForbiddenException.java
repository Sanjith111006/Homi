package com.homi.common.error;

/** {@code 403}: authenticated but not permitted, e.g. {@code OWNER_ONLY} or {@code HOUSEHOLD_REQUIRED}. */
public class ForbiddenException extends HomiException {

    public ForbiddenException(ErrorCode code) {
        super(code, null);
    }
}
