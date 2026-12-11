package com.homi.wardrobe.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/**
 * API.md §8.9 Wardrobe (FR-WARD-01 to 07, J7). The clock starts on Thursday 10 December 2026 at
 * 13:30 in Asia/Kolkata. Photos go to the local image adapter, as no CLOUDINARY_URL is set.
 */
class WardrobeIntegrationTest extends IntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    private Household household;
    private Session owner;
    private Session member;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
        member = api.memberOf(household, "Ravi");
    }

    @Test
    void wardrobesArePrivateToTheirOwner() throws Exception {
        String shirt = createItem(owner, "Blue shirt", "TOP", "BLUE");

        mvc.perform(get("/api/v1/wardrobe/items").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name").value("Blue shirt"))
                .andExpect(jsonPath("$.items[0].seasons[0]").value("ALL"))
                .andExpect(jsonPath("$.items[0].photoUrl").value(nullValue()))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/v1/wardrobe/items").with(member.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
        mvc.perform(api.asJson(patch("/api/v1/wardrobe/items/" + shirt), member, Map.of("colour", "RED")))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/wardrobe/items/" + shirt).with(member.auth()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/wardrobe/items")).andExpect(status().isUnauthorized());
    }

    @Test
    void itemsAreValidatedAndFilteredAndEdited() throws Exception {
        mvc.perform(api.asJson(post("/api/v1/wardrobe/items"), owner,
                        Map.of("category", "TOP", "colour", "BLUE", "occasions", List.of())))
                .andExpect(status().isBadRequest());
        String shirt = createItem(owner, "Shirt", "TOP", "BLUE");
        createItem(owner, "Jeans", "BOTTOM", "NAVY");

        mvc.perform(get("/api/v1/wardrobe/items?category=BOTTOM").with(owner.auth()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name").value("Jeans"));
        mvc.perform(api.asJson(patch("/api/v1/wardrobe/items/" + shirt), owner,
                        Map.of("colour", "WHITE", "seasons", List.of("SUMMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.colour").value("WHITE"))
                .andExpect(jsonPath("$.name").value("Shirt"))
                .andExpect(jsonPath("$.seasons[0]").value("SUMMER"));
        mvc.perform(get("/api/v1/wardrobe/items?size=101").with(owner.auth()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void photosAreCheckedByContentAndStoredLocally_FR_WARD_02() throws Exception {
        String shirt = createItem(owner, "Shirt", "TOP", "BLUE");

        mvc.perform(multipart(HttpMethod.PUT, "/api/v1/wardrobe/items/" + shirt + "/photo")
                        .file(new MockMultipartFile("file", "shirt.png", "image/png", "GIF89a....".getBytes()))
                        .with(owner.auth()))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));

        String photoUrl = api.read(mvc.perform(multipart(HttpMethod.PUT,
                                "/api/v1/wardrobe/items/" + shirt + "/photo")
                        .file(new MockMultipartFile("file", "shirt.jpg", "image/jpeg", PNG))
                        .with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shirt))
                .andExpect(jsonPath("$.photoUrl").value(startsWith("/dev-images/")))
                .andExpect(jsonPath("$.thumbnailUrl").value(startsWith("/dev-images/")))
                .andExpect(jsonPath("$.warnings").doesNotExist())
                .andReturn().getResponse()).get("photoUrl").asText();
        mvc.perform(get(photoUrl)).andExpect(status().isOk());

        mvc.perform(delete("/api/v1/wardrobe/items/" + shirt + "/photo").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrl").value(nullValue()));
    }

    @Test
    void suggestionsNameMissingCategoriesThenOfferOutfits_FR_WARD_07() throws Exception {
        createItem(owner, "Shirt", "TOP", "WHITE");

        suggestions(owner, "COLLEGE_OFFICE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestions", hasSize(0)))
                .andExpect(jsonPath("$.missingCategories[0]").value("BOTTOM"))
                .andExpect(jsonPath("$.missingCategories[1]").value("FOOTWEAR"))
                .andExpect(jsonPath("$.weather").value(nullValue()));

        createItem(owner, "Chinos", "BOTTOM", "BEIGE");
        createItem(owner, "Loafers", "FOOTWEAR", "BROWN");
        suggestions(owner, "COLLEGE_OFFICE")
                .andExpect(jsonPath("$.suggestions", hasSize(1)))
                .andExpect(jsonPath("$.suggestions[0].items", hasSize(3)))
                .andExpect(jsonPath("$.suggestions[0].occasion").value("COLLEGE_OFFICE"))
                .andExpect(jsonPath("$.suggestions[0].score").value(100))
                .andExpect(jsonPath("$.missingCategories", hasSize(0)));
        mvc.perform(get("/api/v1/outfits/suggestions?occasion=COLLEGE_OFFICE&shuffle=21").with(owner.auth()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void wearTodayMarksItemsAndCanBeUndone_J7() throws Exception {
        List<String> outfit = List.of(createItem(owner, "Shirt", "TOP", "WHITE"),
                createItem(owner, "Chinos", "BOTTOM", "BEIGE"), createItem(owner, "Loafers", "FOOTWEAR", "BROWN"));

        JsonNode result = api.read(mvc.perform(api.asJson(post("/api/v1/outfits/wear"), owner,
                        Map.of("clothingItemIds", outfit, "occasion", "COLLEGE_OFFICE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(3)))
                .andExpect(jsonPath("$.data.saved").value(false))
                .andExpect(jsonPath("$.data.lastWornOn").value("2026-12-10"))
                .andExpect(jsonPath("$.linkedChanges.changes[0].module").value("WARDROBE"))
                .andExpect(jsonPath("$.linkedChanges.changes[0].summary").value("Marked 3 items as worn today"))
                .andExpect(jsonPath("$.linkedChanges.changes[0].targetPath").value("/wardrobe"))
                .andExpect(jsonPath("$.suggestions[0].type").value("IRON_OUTFIT"))
                .andReturn().getResponse());
        mvc.perform(get("/api/v1/wardrobe/items").with(owner.auth()))
                .andExpect(jsonPath("$.items[0].lastWornOn").value("2026-12-10"));
        // Worn today, so not suggested again (US-62).
        suggestions(owner, "COLLEGE_OFFICE").andExpect(jsonPath("$.suggestions", hasSize(0)));

        String batchId = result.get("linkedChanges").get("actionBatchId").asText();
        mvc.perform(post("/api/v1/action-batches/" + batchId + "/undo").with(owner.auth())
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.undoneChanges[0]").value("Marked 3 items as worn today"));
        mvc.perform(get("/api/v1/wardrobe/items").with(owner.auth()))
                .andExpect(jsonPath("$.items[0].lastWornOn").value(nullValue()))
                .andExpect(jsonPath("$.items[1].lastWornOn").value(nullValue()));
        suggestions(owner, "COLLEGE_OFFICE").andExpect(jsonPath("$.suggestions", hasSize(1)));
    }

    @Test
    void invalidCombinationsAreRejected() throws Exception {
        List<String> twoTops = List.of(createItem(owner, "A", "TOP", "WHITE"), createItem(owner, "B", "TOP", "BLUE"));

        mvc.perform(api.asJson(post("/api/v1/outfits/wear"), owner,
                        Map.of("clothingItemIds", twoTops, "occasion", "COLLEGE_OFFICE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("clothingItemIds"));
        mvc.perform(api.asJson(post("/api/v1/outfits/wear"), member,
                        Map.of("clothingItemIds", twoTops, "occasion", "COLLEGE_OFFICE")))
                .andExpect(status().isNotFound());
    }

    @Test
    void savingIsIdempotentAndDeletingAnItemRemovesBrokenOutfits_US_63() throws Exception {
        String shoes = createItem(owner, "Loafers", "FOOTWEAR", "BROWN");
        List<String> outfit = List.of(createItem(owner, "Shirt", "TOP", "WHITE"),
                createItem(owner, "Chinos", "BOTTOM", "BEIGE"), shoes);

        String first = save(outfit);
        String second = save(List.of(outfit.get(2), outfit.get(0), outfit.get(1)));
        org.assertj.core.api.Assertions.assertThat(second).isEqualTo(first);
        mvc.perform(get("/api/v1/outfits/saved").with(owner.auth()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].saved").value(true));
        mvc.perform(get("/api/v1/outfits/saved").with(member.auth()))
                .andExpect(jsonPath("$.items", hasSize(0)));

        mvc.perform(delete("/api/v1/wardrobe/items/" + shoes).with(owner.auth()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/outfits/saved").with(owner.auth()))
                .andExpect(jsonPath("$.items", hasSize(0)));
        mvc.perform(delete("/api/v1/outfits/saved/" + first).with(owner.auth()))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsavingRemovesTheOutfitFromTheSavedList() throws Exception {
        String id = save(List.of(createItem(owner, "Dress", "DRESS", "BLUE"),
                createItem(owner, "Heels", "FOOTWEAR", "BLACK")));

        mvc.perform(delete("/api/v1/outfits/saved/" + id).with(owner.auth())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/outfits/saved").with(owner.auth())).andExpect(jsonPath("$.items", hasSize(0)));
    }

    private String save(List<String> itemIds) throws Exception {
        return api.read(mvc.perform(api.asJson(post("/api/v1/outfits/saved"), owner,
                                Map.of("clothingItemIds", itemIds, "occasion", "COLLEGE_OFFICE")))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse())
                .get("id").asText();
    }

    private ResultActions suggestions(Session session, String occasion) throws Exception {
        return mvc.perform(get("/api/v1/outfits/suggestions?occasion=" + occasion).with(session.auth()));
    }

    private String createItem(Session session, String name, String category, String colour) throws Exception {
        return api.read(mvc.perform(api.asJson(post("/api/v1/wardrobe/items"), session,
                                Map.of("name", name, "category", category, "colour", colour,
                                        "occasions", List.of("COLLEGE_OFFICE", "CASUAL"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse())
                .get("id").asText();
    }
}
