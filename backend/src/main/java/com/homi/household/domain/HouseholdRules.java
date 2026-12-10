package com.homi.household.domain;

import java.time.DateTimeException;
import java.time.ZoneId;

/** Household business constants and pure checks (PRD A3, FR-HH-07, DESIGN §3.5). */
public final class HouseholdRules {

    /** PRD A3. */
    public static final int MAX_MEMBERS = 10;
    /** FR-HH-07 default timezone; matches the column default. */
    public static final String DEFAULT_TIMEZONE = "Asia/Kolkata";
    /** DESIGN §3.5: ten member colours, assigned in join order. */
    public static final int MEMBER_COLOURS = 10;

    private HouseholdRules() {
    }

    /** Next avatar colour after {@code current}, cycling 1…10. */
    public static int nextColour(int current) {
        return current % MEMBER_COLOURS + 1;
    }

    /** True for IANA region IDs such as {@code Asia/Kolkata}; offsets like {@code +05:30} are rejected. */
    public static boolean isValidTimezone(String timezone) {
        if (timezone == null || !ZoneId.getAvailableZoneIds().contains(timezone)) {
            return false;
        }
        try {
            ZoneId.of(timezone);
            return true;
        } catch (DateTimeException invalid) {
            return false;
        }
    }
}
