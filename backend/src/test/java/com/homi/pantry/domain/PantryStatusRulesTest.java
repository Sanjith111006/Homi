package com.homi.pantry.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PantryStatusRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private static BatchSnapshot batch(String quantity, LocalDate expiry) {
        return new BatchSnapshot(UUID.randomUUID(), new BigDecimal(quantity), expiry, false);
    }

    private static BatchSnapshot keptBatch(String quantity, LocalDate expiry) {
        return new BatchSnapshot(UUID.randomUUID(), new BigDecimal(quantity), expiry, true);
    }

    @Nested
    class BatchStatusRules {

        @Test
        void batchWithoutExpiryIsOk() {
            assertThat(PantryStatusRules.batchStatus(batch("1", null), TODAY)).isEqualTo(BatchStatus.OK);
        }

        @Test
        void expiryTodayAndUpToTwoDaysAwayIsExpiringSoon_FR_PAN_05() {
            assertThat(PantryStatusRules.batchStatus(batch("1", TODAY), TODAY)).isEqualTo(BatchStatus.EXPIRING_SOON);
            assertThat(PantryStatusRules.batchStatus(batch("1", TODAY.plusDays(2)), TODAY)).isEqualTo(BatchStatus.EXPIRING_SOON);
        }

        @Test
        void expiryThreeDaysAwayIsOk() {
            assertThat(PantryStatusRules.batchStatus(batch("1", TODAY.plusDays(3)), TODAY)).isEqualTo(BatchStatus.OK);
        }

        @Test
        void expiryBeforeTodayIsExpired_FR_PAN_05() {
            assertThat(PantryStatusRules.batchStatus(batch("1", TODAY.minusDays(1)), TODAY)).isEqualTo(BatchStatus.EXPIRED);
        }

        @Test
        void expiredBatchTheUserKeptIsExpiredKept_FR_PAN_09() {
            assertThat(PantryStatusRules.batchStatus(keptBatch("1", TODAY.minusDays(1)), TODAY))
                    .isEqualTo(BatchStatus.EXPIRED_KEPT);
        }
    }

    @Nested
    class ItemStatusRules {

        @Test
        void healthyItemHasNoStatus() {
            assertThat(PantryStatusRules.itemStatuses(List.of(batch("5", TODAY.plusDays(10))), BigDecimal.ONE, TODAY))
                    .isEmpty();
        }

        @Test
        void totalAtOrBelowThresholdIsLowStock_FR_PAN_05() {
            List<BatchSnapshot> batches = List.of(batch("0.5", null), batch("0.5", TODAY.plusDays(10)));
            assertThat(PantryStatusRules.itemStatuses(batches, BigDecimal.ONE, TODAY))
                    .containsExactly(PantryItemStatus.LOW_STOCK);
        }

        @Test
        void zeroTotalIsOutOfStockAndLowStock_FR_PAN_05() {
            assertThat(PantryStatusRules.itemStatuses(List.of(), BigDecimal.ZERO, TODAY))
                    .containsExactlyInAnyOrder(PantryItemStatus.LOW_STOCK, PantryItemStatus.OUT_OF_STOCK);
        }

        @Test
        void combinesExpiringAndExpiredBatches() {
            List<BatchSnapshot> batches = List.of(batch("1", TODAY.minusDays(2)), batch("1", TODAY.plusDays(1)));
            assertThat(PantryStatusRules.itemStatuses(batches, BigDecimal.ZERO, TODAY))
                    .containsExactlyInAnyOrder(PantryItemStatus.EXPIRED, PantryItemStatus.EXPIRING_SOON);
        }

        @Test
        void keptExpiredBatchNoLongerFlagsTheItem_FR_PAN_09() {
            assertThat(PantryStatusRules.itemStatuses(List.of(keptBatch("1", TODAY.minusDays(3))), BigDecimal.ZERO, TODAY))
                    .isEmpty();
        }

        @Test
        void emptyBatchesDoNotRaiseExpiryStatuses() {
            assertThat(PantryStatusRules.itemStatuses(List.of(batch("0", TODAY.minusDays(1))), BigDecimal.ZERO, TODAY))
                    .doesNotContain(PantryItemStatus.EXPIRED);
        }
    }

    @Nested
    class Visibility {

        @Test
        void outOfStockItemStaysVisibleForSevenDays_FR_PAN_06() {
            assertThat(PantryStatusRules.isHidden(TODAY.minusDays(7), TODAY)).isFalse();
        }

        @Test
        void outOfStockItemIsHiddenAfterSevenDays_FR_PAN_06() {
            assertThat(PantryStatusRules.isHidden(TODAY.minusDays(8), TODAY)).isTrue();
        }

        @Test
        void itemInStockIsNeverHidden() {
            assertThat(PantryStatusRules.isHidden(null, TODAY)).isFalse();
        }
    }
}
