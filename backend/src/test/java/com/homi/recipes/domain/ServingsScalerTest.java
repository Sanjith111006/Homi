package com.homi.recipes.domain;

import com.homi.recipes.application.MealType;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class ServingsScalerTest {

    @Test
    void scalesQuantitiesLinearly_FR_COOK_08() {
        assertThat(ServingsScaler.scale(new BigDecimal("200"), 4, 6)).isEqualByComparingTo("300");
        assertThat(ServingsScaler.scale(new BigDecimal("250"), 3, 1)).isEqualByComparingTo("83.333");
    }

    @Test
    void rejectsServingsOutsideOneToTwenty() {
        assertThatThrownBy(() -> ServingsScaler.scale(BigDecimal.ONE, 4, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ServingsScaler.scale(BigDecimal.ONE, 4, 21)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mealTypesHaveTheDocumentedDefaultTimes_FR_COOK_08() {
        assertThat(MealType.BREAKFAST.defaultTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(MealType.LUNCH.defaultTime()).isEqualTo(LocalTime.of(13, 0));
        assertThat(MealType.SNACK.defaultTime()).isEqualTo(LocalTime.of(17, 0));
        assertThat(MealType.DINNER.defaultTime()).isEqualTo(LocalTime.of(20, 0));
    }
}
