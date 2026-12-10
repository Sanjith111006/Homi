package com.homi.common.error;

/** {@code 404}: missing, or outside the caller's household or user scope (API.md §4.1). */
public class NotFoundException extends HomiException {

    public NotFoundException() {
        super(ErrorCode.NOT_FOUND, null);
    }

    public NotFoundException(ErrorCode code) {
        super(code, null);
    }
}
