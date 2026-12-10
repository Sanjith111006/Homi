package com.homi.pantry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.homi.pantry.domain.BatchDeductionPlanner.BatchDeduction;
import com.homi.pantry.domain.BatchDeductionPlanner.DeductionPlan;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BatchDeductionPlannerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private static BatchSnapshot batch(String quantity, LocalDate expiry) {
        return new BatchSnapshot(UUID.randomUUID(), new BigDecimal(quantity), expiry, false);
    }

    @Test
    void deductsFromEarliestExpiringBatchFirst_FR_PAN_07() {
        BatchSnapshot later = batch("500", TODAY.plusDays(5));
        BatchSnapshot earlier = batch("200", TODAY.plusDays(1));

        DeductionPlan plan = BatchDeductionPlanner.plan(List.of(later, earlier), new BigDecimal("300"));

        assertThat(plan.deductions()).containsExactly(
                new BatchDeduction(earlier.id(), new BigDecimal("200"), new BigDecimal("0")),
                new BatchDeduction(later.id(), new BigDecimal("100"), new BigDecimal("400")));
        assertThat(plan.deductions().get(0).isDepleted()).isTrue();
        assertThat(plan.isClamped()).isFalse();
    }

    @Test
    void usesBatchesWithoutExpiryLast_FR_PAN_07() {
        BatchSnapshot noExpiry = batch("1", null);
        BatchSnapshot dated = batch("1", TODAY.plusDays(30));

        DeductionPlan plan = BatchDeductionPlanner.plan(List.of(noExpiry, dated), new BigDecimal("1"));

        assertThat(plan.deductions()).extracting(BatchDeduction::batchId).containsExactly(dated.id());
    }

    @Test
    void reportsShortfallInsteadOfGoingNegative() {
        DeductionPlan plan = BatchDeductionPlanner.plan(List.of(batch("2", null)), new BigDecimal("5"));

        assertThat(plan.isClamped()).isTrue();
        assertThat(plan.shortfall()).isEqualByComparingTo("3");
        assertThat(plan.deductions().get(0).remaining()).isEqualByComparingTo("0");
    }

    @Test
    void skipsEmptyBatchesAndStopsOnceCovered() {
        BatchSnapshot empty = batch("0", TODAY);
        BatchSnapshot first = batch("4", TODAY.plusDays(1));
        BatchSnapshot untouched = batch("4", TODAY.plusDays(2));

        DeductionPlan plan = BatchDeductionPlanner.plan(List.of(untouched, empty, first), new BigDecimal("4"));

        assertThat(plan.deductions()).extracting(BatchDeduction::batchId).containsExactly(first.id());
    }

    @Test
    void rejectsNonPositiveAmounts() {
        assertThatThrownBy(() -> BatchDeductionPlanner.plan(List.of(), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
