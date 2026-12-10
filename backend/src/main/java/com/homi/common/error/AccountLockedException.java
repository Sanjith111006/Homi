package com.homi.common.error;

/** {@code 423 ACCOUNT_LOCKED} after too many failed logins (FR-ACC-05). */
public class AccountLockedException extends HomiException {

    private final long retryAfterSeconds;

    public AccountLockedException(long retryAfterSeconds) {
        super(ErrorCode.ACCOUNT_LOCKED, null);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    @Override
    public Long retryAfterSeconds() {
        return retryAfterSeconds;
    }
}
