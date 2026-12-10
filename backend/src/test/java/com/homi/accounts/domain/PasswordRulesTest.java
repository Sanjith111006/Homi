package com.homi.accounts.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PasswordRulesTest {

    @ParameterizedTest
    @CsvSource({
            "'', REQUIRED",
            "abc1234, TOO_SHORT",
            "abcdefgh, INVALID_FORMAT",
            "12345678, INVALID_FORMAT"
    })
    void rejectsPasswordsThatBreakUS01(String password, String expectedCode) {
        assertThat(PasswordRules.violation(password)).contains(expectedCode);
    }

    @Test
    void acceptsEightCharactersWithALetterAndANumber_US_01() {
        assertThat(PasswordRules.violation("abcdefg1")).isEmpty();
    }

    @Test
    void acceptsExactly72BytesAndRejects73_API_3_5() {
        String seventyTwo = "a1" + "x".repeat(70);

        assertThat(PasswordRules.violation(seventyTwo)).isEmpty();
        assertThat(PasswordRules.violation(seventyTwo + "x")).contains("TOO_LONG");
    }

    @Test
    void countsBytesNotCharactersForTheBcryptLimit() {
        // 30 three-byte characters = 90 bytes, although only 32 characters long
        String multiByte = "a1" + "€".repeat(30);

        assertThat(PasswordRules.violation(multiByte)).contains("TOO_LONG");
    }

    @Test
    void rejectsNull() {
        assertThat(PasswordRules.violation(null)).contains("REQUIRED");
    }
}
