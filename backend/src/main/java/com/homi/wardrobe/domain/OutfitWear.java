package com.homi.wardrobe.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** DATABASE.md §4.8 {@code outfit_wears}: one "Wear today" per outfit and household-local day. */
@Entity
@Table(name = "outfit_wears")
public class OutfitWear {

    @EmbeddedId
    private Key id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected OutfitWear() {
    }

    public OutfitWear(UUID outfitId, LocalDate wornOn, Instant createdAt) {
        this.id = new Key(outfitId, wornOn);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public Key getId() {
        return id;
    }

    @Embeddable
    public static class Key implements Serializable {

        @Column(name = "outfit_id", nullable = false)
        private UUID outfitId;

        @Column(name = "worn_on", nullable = false)
        private LocalDate wornOn;

        protected Key() {
        }

        public Key(UUID outfitId, LocalDate wornOn) {
            this.outfitId = Objects.requireNonNull(outfitId);
            this.wornOn = Objects.requireNonNull(wornOn);
        }

        public UUID getOutfitId() {
            return outfitId;
        }

        public LocalDate getWornOn() {
            return wornOn;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && outfitId.equals(key.outfitId) && wornOn.equals(key.wornOn);
        }

        @Override
        public int hashCode() {
            return Objects.hash(outfitId, wornOn);
        }
    }
}
