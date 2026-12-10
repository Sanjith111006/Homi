package com.homi.accounts.domain;

import java.util.Locale;

/** Emails are stored trimmed and lower-cased (FR-ACC-01). */
public final class EmailAddresses {

    private EmailAddresses() {
    }

    public static String normalise(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
