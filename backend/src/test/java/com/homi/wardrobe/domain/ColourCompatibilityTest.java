package com.homi.wardrobe.domain;

import static com.homi.wardrobe.domain.ClothingColour.BEIGE;
import static com.homi.wardrobe.domain.ClothingColour.BLACK;
import static com.homi.wardrobe.domain.ClothingColour.BLUE;
import static com.homi.wardrobe.domain.ClothingColour.BROWN;
import static com.homi.wardrobe.domain.ClothingColour.GREEN;
import static com.homi.wardrobe.domain.ClothingColour.PINK;
import static com.homi.wardrobe.domain.ClothingColour.RED;
import static com.homi.wardrobe.domain.ClothingColour.YELLOW;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** DB4 / ADR 0009: the colour table in code. */
class ColourCompatibilityTest {

    @Test
    void neutralsGoWithEverything() {
        for (ClothingColour colour : ClothingColour.values()) {
            assertThat(ColourCompatibility.score(BLACK, colour)).isEqualTo(ColourCompatibility.NEUTRAL);
        }
    }

    @Test
    void pairsAreSymmetric() {
        for (ClothingColour first : ClothingColour.values()) {
            for (ClothingColour second : ClothingColour.values()) {
                assertThat(ColourCompatibility.score(first, second))
                        .isEqualTo(ColourCompatibility.score(second, first));
            }
        }
    }

    @Test
    void knownPairsScoreAsListed() {
        assertThat(ColourCompatibility.score(BLUE, BROWN)).isEqualTo(ColourCompatibility.GOOD);
        assertThat(ColourCompatibility.score(RED, PINK)).isEqualTo(ColourCompatibility.CLASH);
        assertThat(ColourCompatibility.score(RED, GREEN)).isEqualTo(ColourCompatibility.CLASH);
        assertThat(ColourCompatibility.score(GREEN, GREEN)).isEqualTo(ColourCompatibility.SAME_COLOUR);
        assertThat(ColourCompatibility.score(GREEN, YELLOW)).isEqualTo(ColourCompatibility.OK);
    }

    @Test
    void anOutfitScoresAsItsWeakestPair() {
        assertThat(ColourCompatibility.score(List.of(BEIGE, BLUE, BROWN))).isEqualTo(ColourCompatibility.GOOD);
        assertThat(ColourCompatibility.score(List.of(BLACK, RED, PINK))).isEqualTo(ColourCompatibility.CLASH);
        assertThat(ColourCompatibility.score(List.of(BLACK))).isEqualTo(ColourCompatibility.NEUTRAL);
    }
}
