package com.homi.recipes.application;

import java.util.Set;
import java.util.UUID;

import com.homi.household.application.HouseholdDirectory;

import org.springframework.stereotype.Component;

/** Staples come from the household module's public interface (API.md §9.1). */
@Component
class DirectoryHouseholdStaples implements HouseholdStaples {

    private final HouseholdDirectory directory;

    DirectoryHouseholdStaples(HouseholdDirectory directory) {
        this.directory = directory;
    }

    @Override
    public Set<UUID> stapleIngredientIds(UUID householdId) {
        return directory.stapleIngredientIds(householdId);
    }
}
