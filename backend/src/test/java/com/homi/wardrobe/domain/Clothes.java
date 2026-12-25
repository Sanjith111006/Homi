package com.homi.wardrobe.domain;

import com.homi.wardrobe.domain.DayWeather.Condition;
import com.homi.wardrobe.domain.DayWeather.Source;
import com.homi.wardrobe.domain.OutfitEngine.Piece;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Builds garments and weather for the stylist tests. */
final class Clothes {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private Clothes() {
    }

    static Garment garment(String label, ClothingCategory category, ClothingColour colour, Warmth warmth,
                           Occasion... occasions) {
        return new Garment(new Piece(UUID.nameUUIDFromBytes(label.getBytes()), category, Optional.empty(), colour,
                Set.of(occasions), Set.of(Season.ALL), Optional.empty()), label, Optional.of(Pattern.SOLID), warmth, false, false);
    }

    static Garment accessory(String label, ClothingType type, ClothingColour colour, Occasion... occasions) {
        return new Garment(new Piece(UUID.nameUUIDFromBytes(label.getBytes()), type.category(), Optional.of(type),
                colour, Set.of(occasions), Set.of(Season.ALL), Optional.empty()), label, Optional.of(Pattern.SOLID),
                Warmth.LIGHT, false, false);
    }

    static Garment rainReady(Garment garment) {
        return new Garment(garment.piece(), garment.label(), garment.pattern(), garment.warmth(), true, false);
    }

    static Garment patterned(Garment garment) {
        return new Garment(garment.piece(), garment.label(), Optional.of(Pattern.PRINTED), garment.warmth(), false,
                false);
    }

    static Garment worn(Garment garment, LocalDate date) {
        Piece piece = garment.piece();
        return new Garment(new Piece(piece.id(), piece.category(), piece.type(), piece.colour(), piece.occasions(),
                piece.seasons(), Optional.of(date)), garment.label(), garment.pattern(), garment.warmth(), garment.rainReady(), false);
    }

    static DayWeather weather(LocalDate date, int feelsLike, int rainChance) {
        return new DayWeather(date, rainChance >= 50 ? Condition.RAIN : Condition.CLEAR, feelsLike - 5, feelsLike + 2,
                feelsLike, Optional.of(rainChance), 10, Source.FORECAST);
    }
}
