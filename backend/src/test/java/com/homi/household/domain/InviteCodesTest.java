package com.homi.household.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Random;
import org.junit.jupiter.api.Test;

class InviteCodesTest {

    @Test
    void generatesSixCharactersWithoutAmbiguousOnes_FR_HH_02() {
        Random random = new Random(42);
        for (int i = 0; i < 1_000; i++) {
            assertThat(InviteCodes.generate(random)).matches("^[A-HJ-NP-Z2-9]{6}$");
        }
    }

    @Test
    void usesTheWholeAlphabet() {
        Random random = new Random(7);
        StringBuilder all = new StringBuilder();
        for (int i = 0; i < 1_000; i++) {
            all.append(InviteCodes.generate(random));
        }
        assertThat(all.chars().distinct().count()).isEqualTo(InviteCodes.ALPHABET.length());
    }

    @Test
    void normalisesCodesCaseInsensitively_US_04() {
        assertThat(InviteCodes.normalise(" abc2de ")).isEqualTo("ABC2DE");
    }
}
