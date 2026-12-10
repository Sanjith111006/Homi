package com.homi.household.domain;

import java.util.Locale;
import java.util.random.RandomGenerator;

/**
 * Invite codes (FR-HH-02): 6 uppercase letters and digits without the ambiguous {@code 0 O 1 I},
 * matching {@code ck_households__invite_code_format}. Codes are compared case-insensitively.
 */
public final class InviteCodes {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    public static final int LENGTH = 6;

    private InviteCodes() {
    }

    public static String generate(RandomGenerator random) {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    /** Upper-cased, trimmed form used for lookup (US-04: codes are case-insensitive). */
    public static String normalise(String code) {
        return code.strip().toUpperCase(Locale.ROOT);
    }
}
