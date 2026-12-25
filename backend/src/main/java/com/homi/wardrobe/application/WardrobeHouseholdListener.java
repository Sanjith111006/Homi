package com.homi.wardrobe.application;

import com.homi.household.domain.events.MemberRemoved;
import com.homi.wardrobe.domain.ClothingItem;
import com.homi.wardrobe.persistence.ClothingItemRepository;
import com.homi.wardrobe.persistence.OutfitRepository;
import com.homi.wardrobe.persistence.TripRepository;
import com.homi.wardrobe.persistence.WeatherCityRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * A member who leaves or is removed loses their wardrobe in that household, in the same
 * transaction (DATABASE.md §5.1). Photos are deleted from storage after commit.
 */
@Component
class WardrobeHouseholdListener {

    private final ClothingItemRepository items;
    private final OutfitRepository outfits;
    private final TripRepository trips;
    private final WeatherCityRepository weatherCities;
    private final ImageStorage images;

    WardrobeHouseholdListener(ClothingItemRepository items, OutfitRepository outfits, TripRepository trips,
                              WeatherCityRepository weatherCities, ImageStorage images) {
        this.items = items;
        this.outfits = outfits;
        this.trips = trips;
        this.weatherCities = weatherCities;
        this.images = images;
    }

    @EventListener
    void onMemberRemoved(MemberRemoved event) {
        outfits.deleteAll(outfits.findByHouseholdIdAndUserId(event.householdId(), event.userId()));
        trips.deleteAll(trips.findByHouseholdIdAndUserIdOrderByStartsOnDescIdAsc(event.householdId(), event.userId()));
        weatherCities.deleteAll(weatherCities.findByHouseholdIdAndUserId(event.householdId(), event.userId()));
        List<ClothingItem> clothing = items.findByHouseholdIdAndUserId(event.householdId(), event.userId());
        List<String> photos = clothing.stream()
                .map(ClothingItem::getPhotoPublicId)
                .flatMap(Optional::stream)
                .toList();
        items.deleteAll(clothing);
        if (!photos.isEmpty() && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    photos.forEach(images::delete);
                }
            });
        }
    }
}
