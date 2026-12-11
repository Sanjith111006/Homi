package com.homi.notifications.push;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.firebase.ErrorCode;
import com.google.firebase.messaging.MessagingErrorCode;
import org.junit.jupiter.api.Test;

class FcmErrorsTest {

    @Test
    void unregisteredAndInvalidTokensAreDeleted_API_10_2() {
        assertThat(FcmErrors.classify(MessagingErrorCode.UNREGISTERED, ErrorCode.NOT_FOUND))
                .isEqualTo(FcmErrors.Outcome.INVALID_TOKEN);
        assertThat(FcmErrors.classify(MessagingErrorCode.INVALID_ARGUMENT, ErrorCode.INVALID_ARGUMENT))
                .isEqualTo(FcmErrors.Outcome.INVALID_TOKEN);
    }

    @Test
    void networkErrors5xxAnd429AreRetriedOnce_API_10_2() {
        assertThat(FcmErrors.classify(MessagingErrorCode.UNAVAILABLE, ErrorCode.UNAVAILABLE))
                .isEqualTo(FcmErrors.Outcome.RETRY);
        assertThat(FcmErrors.classify(MessagingErrorCode.QUOTA_EXCEEDED, ErrorCode.RESOURCE_EXHAUSTED))
                .isEqualTo(FcmErrors.Outcome.RETRY);
        assertThat(FcmErrors.classify(null, ErrorCode.DEADLINE_EXCEEDED)).isEqualTo(FcmErrors.Outcome.RETRY);
        assertThat(FcmErrors.classify(null, ErrorCode.UNKNOWN)).isEqualTo(FcmErrors.Outcome.RETRY);
    }

    @Test
    void otherFailuresAreNotRetried() {
        assertThat(FcmErrors.classify(MessagingErrorCode.THIRD_PARTY_AUTH_ERROR, ErrorCode.UNAUTHENTICATED))
                .isEqualTo(FcmErrors.Outcome.FAIL);
        assertThat(FcmErrors.classify(MessagingErrorCode.SENDER_ID_MISMATCH, ErrorCode.PERMISSION_DENIED))
                .isEqualTo(FcmErrors.Outcome.FAIL);
        assertThat(FcmErrors.classify(null, ErrorCode.PERMISSION_DENIED)).isEqualTo(FcmErrors.Outcome.FAIL);
        assertThat(FcmErrors.classify(null, null)).isEqualTo(FcmErrors.Outcome.FAIL);
    }
}
