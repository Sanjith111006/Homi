package com.homi.accounts.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EmailAddressesTest {

    @Test
    void normalisesToTrimmedLowerCase_FR_ACC_01() {
        assertThat(EmailAddresses.normalise("  Asha.Rao@Example.COM ")).isEqualTo("asha.rao@example.com");
    }
}
