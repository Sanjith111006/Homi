package com.homi.common.error;

/** {@code 401}: missing or invalid credentials, e.g. {@code INVALID_CREDENTIALS} or {@code REFRESH_INVALID}. */
public class UnauthorizedException extends HomiException {

    public UnauthorizedException(ErrorCode code) {
        super(code, null);
    }
}
