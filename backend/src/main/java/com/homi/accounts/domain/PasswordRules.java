package com.homi.accounts.domain;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Password rules (US-01, API.md §3.5): 8–72 characters, at least one letter and one number.
 * 72 is bcrypt's byte limit, so longer passwords are rejected instead of silently truncated.
 */
public final class PasswordRules {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;

    private PasswordRules() {
    }

    /** The API.md §5.3 field error code for an invalid password, or empty when it is valid. */
    public static Optional<String> violation(String password) {
        if (password == null || password.isEmpty()) {
            return Optional.of("REQUIRED");
        }
        if (password.codePointCount(0, password.length()) < MIN_LENGTH) {
            return Optional.of("TOO_SHORT");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return Optional.of("TOO_LONG");
        }
        boolean hasLetter = password.codePoints().anyMatch(Character::isLetter);
        boolean hasDigit = password.codePoints().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            return Optional.of("INVALID_FORMAT");
        }
        return Optional.empty();
    }
}
