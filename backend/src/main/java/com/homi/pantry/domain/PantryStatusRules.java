package com.homi.pantry.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** Pure pantry status rules (FR-PAN-05, FR-PAN-06, FR-PAN-09). No Spring or database access. */
public final class PantryStatusRules {

    /** FR-PAN-05: a batch is "expiring soon" when its expiry is at most this many days away. */
    public static final int EXPIRING_SOON_DAYS = 2;

    /** FR-PAN-06: out-of-stock items stay visible for this many days, then are hidden. */
    public static final int OUT_OF_STOCK_VISIBLE_DAYS = 7;

    private PantryStatusRules() {
    }

    public static BatchStatus batchStatus(BatchSnapshot batch, LocalDate today) {
        Objects.requireNonNull(today);
        if (!batch.hasExpiry()) {
            return BatchStatus.OK;
        }
        if (batch.expiryDate().isBefore(today)) {
            return batch.expiryAcknowledged() ? BatchStatus.EXPIRED_KEPT : BatchStatus.EXPIRED;
        }
        if (!batch.expiryDate().isAfter(today.plusDays(EXPIRING_SOON_DAYS))) {
            return BatchStatus.EXPIRING_SOON;
        }
        return BatchStatus.OK;
    }

    public static BigDecimal totalQuantity(Collection<BatchSnapshot> batches) {
        return batches.stream().map(BatchSnapshot::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * All statuses that apply to an item. Empty batches are ignored for expiry statuses, and a
     * batch the user chose to keep is no longer flagged as expired (FR-PAN-09).
     */
    public static Set<PantryItemStatus> itemStatuses(
            Collection<BatchSnapshot> batches, BigDecimal lowStockThreshold, LocalDate today) {
        Objects.requireNonNull(lowStockThreshold);
        Set<PantryItemStatus> statuses = EnumSet.noneOf(PantryItemStatus.class);
        for (BatchSnapshot batch : batches) {
            if (batch.quantity().signum() == 0) {
                continue;
            }
            switch (batchStatus(batch, today)) {
                case EXPIRING_SOON -> statuses.add(PantryItemStatus.EXPIRING_SOON);
                case EXPIRED -> statuses.add(PantryItemStatus.EXPIRED);
                case OK, EXPIRED_KEPT -> { }
            }
        }
        BigDecimal total = totalQuantity(batches);
        if (total.compareTo(lowStockThreshold) <= 0) {
            statuses.add(PantryItemStatus.LOW_STOCK);
        }
        if (total.signum() == 0) {
            statuses.add(PantryItemStatus.OUT_OF_STOCK);
        }
        return statuses;
    }

    /** FR-PAN-06: hidden from the default pantry list once out of stock for more than 7 days. */
    public static boolean isHidden(LocalDate outOfStockSince, LocalDate today) {
        return outOfStockSince != null && today.isAfter(outOfStockSince.plusDays(OUT_OF_STOCK_VISIBLE_DAYS));
    }
}
