package com.homi.pantry.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Supported quantity units (FR-PAN-03, DATABASE.md §2.5 {@code unit}).
 *
 * <p>Conversion is only possible within one dimension: g↔kg, ml↔l and pcs↔dozen. Packets,
 * tablespoons and teaspoons are their own dimension, so they convert only to themselves.
 */
public enum Unit {
    G(Dimension.MASS, 1),
    KG(Dimension.MASS, 1000),
    ML(Dimension.VOLUME, 1),
    L(Dimension.VOLUME, 1000),
    PCS(Dimension.COUNT, 1),
    DOZEN(Dimension.COUNT, 12),
    PACKET(Dimension.PACKET, 1),
    TBSP(Dimension.TABLESPOON, 1),
    TSP(Dimension.TEASPOON, 1);

    /** Quantities are stored with 3 decimal places (DR-02, {@code numeric(12,3)}). */
    public static final int QUANTITY_SCALE = 3;

    private enum Dimension { MASS, VOLUME, COUNT, PACKET, TABLESPOON, TEASPOON }

    private final Dimension dimension;
    private final BigDecimal sizeInBaseUnits;

    Unit(Dimension dimension, int sizeInBaseUnits) {
        this.dimension = dimension;
        this.sizeInBaseUnits = BigDecimal.valueOf(sizeInBaseUnits);
    }

    public boolean isConvertibleTo(Unit target) {
        return dimension == Objects.requireNonNull(target).dimension;
    }

    /**
     * Converts {@code amount} of this unit into {@code target}, rounded to {@link #QUANTITY_SCALE}.
     *
     * @return empty when the units belong to different dimensions ({@code UNIT_INCOMPATIBLE})
     */
    public Optional<BigDecimal> convert(BigDecimal amount, Unit target) {
        Objects.requireNonNull(amount);
        if (!isConvertibleTo(target)) {
            return Optional.empty();
        }
        BigDecimal converted = amount.multiply(sizeInBaseUnits)
                .divide(target.sizeInBaseUnits, QUANTITY_SCALE, RoundingMode.HALF_UP);
        return Optional.of(converted);
    }
}
