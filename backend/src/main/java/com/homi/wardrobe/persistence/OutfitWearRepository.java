package com.homi.wardrobe.persistence;

import com.homi.wardrobe.domain.OutfitWear;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutfitWearRepository extends JpaRepository<OutfitWear, OutfitWear.Key> {

    /** Latest wear date per outfit, for {@code Outfit.lastWornOn}. */
    @Query("select w.id.outfitId as outfitId, max(w.id.wornOn) as lastWornOn from OutfitWear w "
            + "where w.id.outfitId in :outfitIds group by w.id.outfitId")
    List<LastWear> findLastWears(@Param("outfitIds") Collection<UUID> outfitIds);

    long countByIdOutfitId(UUID outfitId);

    interface LastWear {

        UUID getOutfitId();

        LocalDate getLastWornOn();
    }
}
