package com.homi.intelligence.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.support.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * The OpenAPI schemas of the intelligence, wardrobe and devices modules follow the contract
 * conventions (API.md §1.2): API.md §7.7 names, every response field required, and nullable
 * fields marked, so the frontend can use the generated types instead of hand-written ones.
 */
class IntelligenceWardrobeDevicesContractTest extends IntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode spec;

    @BeforeEach
    void loadSpec() throws Exception {
        String json = mvc.perform(get("/api/v1/openapi.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        spec = objectMapper.readTree(json);
    }

    @Test
    void schemasUseTheApiMdNames() {
        assertThat(spec.at("/components/schemas").fieldNames()).toIterable()
                .contains("ClothingItem", "Outfit", "OutfitSuggestion", "OutfitSuggestionsResponse", "Device",
                        "DeviceSchedule", "DeviceLogEntry", "WhatsNextItem", "Briefing", "BriefingItem",
                        "RuleSetting", "UpdateClothingItemRequest")
                .doesNotContain("ClothingItemView", "OutfitView", "OutfitSuggestionView", "SuggestionsResponse",
                        "DeviceResponse", "ScheduleResponse", "LogEntryView", "WhatsNextItemResponse",
                        "BriefingResponse", "RuleSettingResponse");
    }

    @Test
    void wardrobeFieldsAreRequiredAndNullableOnesSaySo() {
        JsonNode item = schema("ClothingItem");
        assertThat(texts(item.path("required"))).contains("id", "name", "category", "colour", "occasions",
                "seasons", "photoUrl", "thumbnailUrl", "lastWornOn", "createdAt");
        assertThat(item.at("/properties/name/nullable").asBoolean()).isTrue();
        assertThat(item.at("/properties/photoUrl/nullable").asBoolean()).isTrue();
        assertThat(item.at("/properties/category/nullable").asBoolean()).isFalse();
        assertThat(enumValues(item.at("/properties/category"))).contains("TOP", "FOOTWEAR");
        assertThat(enumValues(item.at("/properties/occasions/items"))).contains("COLLEGE_OFFICE");

        assertThat(schema("Outfit").at("/properties/lastWornOn/nullable").asBoolean()).isTrue();
        JsonNode suggestions = schema("OutfitSuggestionsResponse");
        assertThat(texts(suggestions.path("required"))).contains("suggestions", "missingCategories", "weather");
        assertThat(suggestions.at("/properties/weather/nullable").asBoolean()).isTrue();

        assertThat(schema("UpdateClothingItemRequest").at("/properties/name/nullable").asBoolean()).isTrue();
    }

    @Test
    void deviceAndIntelligenceFieldsAreRequiredAndNullableOnesSaySo() {
        JsonNode device = schema("Device");
        assertThat(texts(device.path("required"))).contains("isOn", "lastChangedAt", "lastChangedBy", "simulated");
        assertThat(device.at("/properties/lastChangedBy/nullable").asBoolean()).isTrue();
        assertThat(device.at("/properties/isOn/type").asText()).isEqualTo("boolean");
        assertThat(schema("DeviceSchedule").at("/properties/nextRunAt/nullable").asBoolean()).isTrue();
        assertThat(schema("DeviceLogEntry").at("/properties/user/nullable").asBoolean()).isTrue();

        JsonNode whatsNext = schema("WhatsNextItem");
        assertThat(whatsNext.at("/properties/targetId/nullable").asBoolean()).isTrue();
        assertThat(enumValues(whatsNext.at("/properties/kind"))).contains("GROCERY_RUN");
        JsonNode briefing = schema("Briefing");
        assertThat(briefing.at("/properties/outfitSuggestion/nullable").asBoolean()).isTrue();
        assertThat(briefing.at("/properties/mealSuggestion/nullable").asBoolean()).isTrue();
        assertThat(enumValues(schema("RuleSetting").at("/properties/ruleId"))).contains("R1", "R11");
    }

    private JsonNode schema(String name) {
        JsonNode schema = spec.at("/components/schemas/" + name);
        assertThat(schema.isMissingNode()).as("schema %s", name).isFalse();
        return schema;
    }

    /** Enum values of a property, inline or behind a {@code $ref}. */
    private List<String> enumValues(JsonNode property) {
        JsonNode target = property;
        if (target.has("allOf")) {
            target = target.path("allOf").get(0);
        }
        if (target.has("$ref")) {
            String ref = target.path("$ref").asText();
            target = schema(ref.substring(ref.lastIndexOf('/') + 1));
        }
        return texts(target.path("enum"));
    }

    private static List<String> texts(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.asText()));
        return values;
    }
}
