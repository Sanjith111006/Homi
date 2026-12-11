package com.homi.notifications.push;

import com.google.firebase.ErrorCode;
import com.google.firebase.messaging.MessagingErrorCode;
import java.util.Set;

/** How an FCM send failure is handled (API.md §10.2). Pure mapping, unit-tested without FCM. */
final class FcmErrors {

    /** The token no longer works: delete the subscription. */
    private static final Set<MessagingErrorCode> INVALID_TOKEN =
            Set.of(MessagingErrorCode.UNREGISTERED, MessagingErrorCode.INVALID_ARGUMENT);
    /** Worth one retry: network trouble, FCM 5xx, or rate limiting (429). */
    private static final Set<MessagingErrorCode> RETRYABLE_MESSAGING =
            Set.of(MessagingErrorCode.UNAVAILABLE, MessagingErrorCode.INTERNAL, MessagingErrorCode.QUOTA_EXCEEDED);
    private static final Set<ErrorCode> RETRYABLE_PLATFORM = Set.of(ErrorCode.UNAVAILABLE, ErrorCode.INTERNAL,
            ErrorCode.DEADLINE_EXCEEDED, ErrorCode.RESOURCE_EXHAUSTED, ErrorCode.UNKNOWN);

    enum Outcome { INVALID_TOKEN, RETRY, FAIL }

    private FcmErrors() {
    }

    /** Either code may be null; FCM-specific codes win over platform codes. */
    static Outcome classify(MessagingErrorCode messagingCode, ErrorCode platformCode) {
        if (messagingCode != null) {
            if (INVALID_TOKEN.contains(messagingCode)) {
                return Outcome.INVALID_TOKEN;
            }
            return RETRYABLE_MESSAGING.contains(messagingCode) ? Outcome.RETRY : Outcome.FAIL;
        }
        return platformCode != null && RETRYABLE_PLATFORM.contains(platformCode) ? Outcome.RETRY : Outcome.FAIL;
    }
}
