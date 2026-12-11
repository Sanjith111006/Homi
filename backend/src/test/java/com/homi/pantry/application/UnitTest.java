package com.homi.pantry.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class UnitTest {

    @Test
    void convertsKilogramsToGrams_FR_PAN_03() {
        assertThat(Unit.KG.convert(new BigDecimal("1.5"), Unit.G)).contains(new BigDecimal("1500.000"));
    }

    @Test
    void convertsMillilitresToLitres_FR_PAN_03() {
        assertThat(Unit.ML.convert(new BigDecimal("250"), Unit.L)).contains(new BigDecimal("0.250"));
    }

    @Test
    void convertsDozenToPiecesAndRoundsPiecesToDozenAtThreeDecimals() {
        assertThat(Unit.DOZEN.convert(BigDecimal.ONE, Unit.PCS)).contains(new BigDecimal("12.000"));
        assertThat(Unit.PCS.convert(BigDecimal.ONE, Unit.DOZEN)).contains(new BigDecimal("0.083"));
    }

    @Test
    void sameUnitConvertsToItself() {
        assertThat(Unit.TBSP.convert(new BigDecimal("2"), Unit.TBSP)).contains(new BigDecimal("2.000"));
    }

    @Test
    void refusesConversionAcrossDimensions_FR_PAN_03() {
        assertThat(Unit.G.convert(BigDecimal.TEN, Unit.PCS)).isEmpty();
        assertThat(Unit.TBSP.convert(BigDecimal.ONE, Unit.ML)).isEmpty();
        assertThat(Unit.TSP.convert(BigDecimal.ONE, Unit.TBSP)).isEmpty();
        assertThat(Unit.PACKET.isConvertibleTo(Unit.PCS)).isFalse();
    }
}
