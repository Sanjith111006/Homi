package com.homi.common.web;

import java.util.regex.Pattern;
import org.slf4j.MDC;

/** Access to the current request ID (API.md §2.4), kept in the logging MDC by {@link RequestIdFilter}. */
public final class RequestIds {

    public static final String HEADER = "X-Request-Id";
    static final String MDC_KEY = "requestId";
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    private RequestIds() {
    }

    /** The current request ID, or {@code null} outside a request. */
    public static String current() {
        return MDC.get(MDC_KEY);
    }

    static boolean isValid(String candidate) {
        return candidate != null && VALID.matcher(candidate).matches();
    }
}
