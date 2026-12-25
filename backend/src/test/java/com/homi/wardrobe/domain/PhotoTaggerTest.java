package com.homi.wardrobe.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** ADR 0032: tags from pixels. Pictures are a garment in the middle of a plain background. */
class PhotoTaggerTest {

    private static final int SIDE = 60;

    @ParameterizedTest
    @CsvSource({"101012,BLACK", "1D2B50,NAVY", "C4302B,RED", "2F62B8,BLUE", "9AC0E4,LIGHT_BLUE", "7A4C2C,BROWN",
            "E9A3BA,PINK", "2F8050,GREEN", "F2CC40,YELLOW", "DDCDAA,BEIGE", "8C8C8F,GREY", "701F2B,MAROON"})
    void findsTheGarmentsColourNotTheBackgrounds(String hex, ClothingColour expected) {
        GarmentTags tags = tag(ClothingCategory.TOP, 0xF4F4F4, (x, y) -> Integer.parseInt(hex, 16));

        assertThat(tags.colour()).isEqualTo(expected);
        assertThat(tags.pattern()).isEqualTo(Pattern.SOLID);
        assertThat(tags.needsReview()).isTrue();
        assertThat(tags.source()).isEqualTo(TagSource.PHOTO);
    }

    @Test
    void aWhiteShirtOnWhiteIsWhite() {
        assertThat(tag(ClothingCategory.TOP, 0xFAFAFA, (x, y) -> 0xF6F6F5).colour()).isEqualTo(ClothingColour.WHITE);
    }

    @Test
    void severalColoursMeanAPattern() {
        int[] colours = {0xC62828, 0xF5F5F3, 0x2C5FB5};

        GarmentTags tags = tag(ClothingCategory.TOP, 0x8E8E90, (x, y) -> colours[(x / 4) % 3]);

        assertThat(tags.pattern()).isEqualTo(Pattern.PRINTED);
        assertThat(tags.occasions()).contains(Occasion.PARTY).doesNotContain(Occasion.FORMAL);
    }

    @Test
    void infersOccasionsFromCategoryAndColour() {
        assertThat(tag(ClothingCategory.FOOTWEAR, 0xF4F4F4, (x, y) -> 0x101012).occasions())
                .contains(Occasion.FORMAL, Occasion.COLLEGE_OFFICE);
        assertThat(tag(ClothingCategory.FOOTWEAR, 0x333333, (x, y) -> 0xF6F6F5).occasions())
                .contains(Occasion.CASUAL).doesNotContain(Occasion.FORMAL);
        assertThat(PhotoTagger.unknown(ClothingCategory.OUTERWEAR, Optional.empty()).warmth()).isEqualTo(Warmth.WARM);
    }

    @Test
    void theTypeSaysMoreThanTheColour() {
        assertThat(typed(ClothingType.KURTA).occasions()).contains(Occasion.ETHNIC_FESTIVE)
                .doesNotContain(Occasion.FORMAL);
        assertThat(typed(ClothingType.BLAZER).occasions()).contains(Occasion.FORMAL).doesNotContain(Occasion.CASUAL);
        assertThat(typed(ClothingType.SWEATER_HOODIE).warmth()).isEqualTo(Warmth.WARM);
        assertThat(typed(ClothingType.CROP_TOP).warmth()).isEqualTo(Warmth.LIGHT);
        assertThat(PhotoTagger.unknown(ClothingCategory.KURTA_SET, Optional.empty()).occasions())
                .contains(Occasion.ETHNIC_FESTIVE);
    }

    private static GarmentTags typed(ClothingType type) {
        return PhotoTagger.unknown(type.category(), Optional.of(type));
    }

    private static GarmentTags tag(ClothingCategory category, int background, IntBinaryOperator garment) {
        int[] rgb = new int[SIDE * SIDE];
        Arrays.setAll(rgb, i -> {
            int x = i % SIDE;
            int y = i / SIDE;
            boolean inside = x >= 12 && x < SIDE - 12 && y >= 10 && y < SIDE - 10;
            return inside ? garment.applyAsInt(x, y) : background;
        });
        return PhotoTagger.tag(category, Optional.empty(), rgb, SIDE, SIDE);
    }
}
