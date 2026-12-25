package com.homi.recipes.application;

import com.homi.household.application.HouseholdDirectory;
import com.homi.household.domain.events.MemberRemoved;
import com.homi.recipes.persistence.RecipeRepository;
import com.homi.wardrobe.application.PhotoStorage;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Recipes belong to the household, so they stay when a member leaves. When the last member goes, the
 * household is being deleted: its recipes go by cascade and their stored photos after commit (DR-04).
 */
@Component
class RecipeHouseholdListener {

    private final HouseholdDirectory directory;
    private final RecipeRepository recipes;
    private final PhotoStorage photos;

    RecipeHouseholdListener(HouseholdDirectory directory, RecipeRepository recipes, PhotoStorage photos) {
        this.directory = directory;
        this.recipes = recipes;
        this.photos = photos;
    }

    @EventListener
    void onMemberRemoved(MemberRemoved event) {
        if (directory.listMembers(event.householdId()).isEmpty()) {
            recipes.findImagePublicIds(event.householdId()).forEach(photos::deleteAfterCommit);
        }
    }
}
