package com.homi.pantry.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Plans a deduction across an item's batches, earliest expiry first and batches without an
 * expiry last (FR-PAN-07). Deductions never take a batch below zero; any amount that cannot be
 * covered is returned as a shortfall so the service can clamp to zero and warn (PRD §13.3).
 */
public final class BatchDeductionPlanner {

    private static final Comparator<BatchSnapshot> EARLIEST_EXPIRY_FIRST =
            Comparator.comparing(BatchSnapshot::expiryDate, Comparator.nullsLast(Comparator.naturalOrder()));

    private BatchDeductionPlanner() {
    }

    /** One batch's share of a deduction. A depleted batch is deleted by the service. */
    public record BatchDeduction(UUID batchId, BigDecimal deducted, BigDecimal remaining) {

        public boolean isDepleted() {
            return remaining.signum() == 0;
        }
    }

    /** The full plan; {@code shortfall} is zero when the stock covered the whole amount. */
    public record DeductionPlan(List<BatchDeduction> deductions, BigDecimal shortfall) {

        public boolean isClamped() {
            return shortfall.signum() > 0;
        }
    }

    public static DeductionPlan plan(Collection<BatchSnapshot> batches, BigDecimal amount) {
        Objects.requireNonNull(amount);
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Deduction amount must be positive");
        }
        List<BatchSnapshot> ordered = batches.stream()
                .filter(batch -> batch.quantity().signum() > 0)
                .sorted(EARLIEST_EXPIRY_FIRST)
                .toList();

        List<BatchDeduction> deductions = new ArrayList<>();
        BigDecimal outstanding = amount;
        for (BatchSnapshot batch : ordered) {
            if (outstanding.signum() == 0) {
                break;
            }
            BigDecimal taken = batch.quantity().min(outstanding);
            deductions.add(new BatchDeduction(batch.id(), taken, batch.quantity().subtract(taken)));
            outstanding = outstanding.subtract(taken);
        }
        return new DeductionPlan(List.copyOf(deductions), outstanding);
    }
}
