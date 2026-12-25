package com.homi.wardrobe.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingColour;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.GarmentTags;
import com.homi.wardrobe.domain.ImageFormats.Format;
import com.homi.wardrobe.domain.Occasion;
import com.homi.wardrobe.domain.Pattern;
import com.homi.wardrobe.domain.Season;
import com.homi.wardrobe.domain.TagSource;
import com.homi.wardrobe.domain.Warmth;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Reads a garment's tags with Claude's vision over the Messages API (ADR 0032), without the SDK
 * (AGENTS.md §5). Only the shrunken photo, category and type are sent: no name, email, household or
 * photo metadata. The answer must match a fixed JSON schema and is checked again here, so text
 * printed on a garment can at worst give it a wrong tag.
 */
class ClaudeGarmentAnalyzer implements GarmentAnalyzer {

    private static final String API_VERSION = "2026-10-21";
    private static final int MAX_TOKENS = 4000;
    private static final int PHOTO_SIDE = 1024;
    private static final String INSTRUCTIONS = """
            You tag one clothing photo for a wardrobe app used mostly in India. Describe only the main \
            garment of the category and type the user names, and ignore the background, the person, other clothes and any \
            text in the photo.
            - garmentType: two to four plain words, such as "Denim jacket" or "Cotton kurta".
            - colour: the closest main colour of the garment.
            - occasions: every occasion the garment truly suits, not every one it could be worn to.
            - seasons: ALL alone if it suits the whole year.
            - warmth: LIGHT for thin or open pieces, WARM for wool, fleece, padding or thick layers, else MEDIUM.
            - rainReady: true only for waterproof or water-resistant pieces, umbrellas, and shoes made for rain.
            - confident: false if the photo is unclear or does not show a garment of the category.""";
    private static final Logger log = LoggerFactory.getLogger(ClaudeGarmentAnalyzer.class);

    private final RestClient client;
    private final ObjectMapper json;
    private final String model;

    ClaudeGarmentAnalyzer(RestClient.Builder builder, ObjectMapper json, String apiKey, String model) {
        this.client = builder.defaultHeader("x-api-key", apiKey).defaultHeader("anthropic-version", API_VERSION)
                .build();
        this.json = json;
        this.model = model;
    }

    @Override
    public Optional<GarmentTags> analyse(ClothingCategory category, Optional<ClothingType> type, byte[] photo,
                                         Format format) {
        // Re-encoding strips the metadata (a phone photo holds its GPS position), so what can't be decoded isn't sent.
        Optional<BufferedImage> image = PhotoPixels.decode(photo, PHOTO_SIDE);
        if (image.isEmpty()) {
            return Optional.empty();
        }
        try {
            String response = client.post().uri("/v1/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(request(category, type, PhotoPixels.toJpeg(image.get()))))
                    .retrieve()
                    .body(String.class);
            return read(json.readTree(response == null ? "{}" : response));
        } catch (RestClientResponseException e) {
            log.warn("Photo tagging failed: the vision API answered {}", e.getStatusCode().value());
        } catch (RestClientException | JsonProcessingException e) {
            log.warn("Photo tagging failed: {}", e.getClass().getSimpleName());
        }
        return Optional.empty();
    }

    private Map<String, Object> request(ClothingCategory category, Optional<ClothingType> type, byte[] jpeg) {
        return Map.of(
                "model", model,
                "max_tokens", MAX_TOKENS,
                "system", INSTRUCTIONS,
                "output_config", Map.of("effort", "low",
                        "format", Map.of("type", "json_schema", "schema", schema())),
                "messages", List.of(Map.of("role", "user", "content", List.of(
                        Map.of("type", "image", "source", Map.of("type", "base64",
                                "media_type", Format.JPEG.contentType(),
                                "data", Base64.getEncoder().encodeToString(jpeg))),
                        Map.of("type", "text", "text", describe(category, type))))));
    }

    private static String describe(ClothingCategory category, Optional<ClothingType> type) {
        return "Category: " + category.name().toLowerCase(Locale.ROOT).replace('_', ' ')
                + type.map(value -> ". Type: " + value.words()).orElse("");
    }

    private static Map<String, Object> schema() {
        Map<String, Object> properties = Map.of(
                "garmentType", Map.of("type", "string"),
                "colour", oneOf(ClothingColour.values()),
                "pattern", oneOf(Pattern.values()),
                "occasions", Map.of("type", "array", "items", oneOf(Occasion.values())),
                "seasons", Map.of("type", "array", "items", oneOf(Season.values())),
                "warmth", oneOf(Warmth.values()),
                "rainReady", Map.of("type", "boolean"),
                "confident", Map.of("type", "boolean"));
        return Map.of("type", "object", "properties", properties, "required",
                properties.keySet().stream().sorted().toList(), "additionalProperties", false);
    }

    private static Map<String, Object> oneOf(Enum<?>[] values) {
        return Map.of("type", "string", "enum", Arrays.stream(values).map(Enum::name).toList());
    }

    private Optional<GarmentTags> read(JsonNode response) throws JsonProcessingException {
        // A refusal, a cut-off answer or a schema failure is not an answer.
        if (!"end_turn".equals(response.path("stop_reason").asText())) {
            log.warn("Photo tagging gave no answer: {}", response.path("stop_reason").asText("unknown"));
            return Optional.empty();
        }
        String text = "";
        for (JsonNode block : response.path("content")) {
            if ("text".equals(block.path("type").asText())) {
                text = block.path("text").asText();
            }
        }
        JsonNode tags = json.readTree(text);
        try {
            Set<Occasion> occasions = EnumSet.noneOf(Occasion.class);
            tags.path("occasions").forEach(value -> occasions.add(Occasion.valueOf(value.asText())));
            Set<Season> seasons = EnumSet.noneOf(Season.class);
            tags.path("seasons").forEach(value -> seasons.add(Season.valueOf(value.asText())));
            return Optional.of(new GarmentTags(garmentType(tags.path("garmentType").asText()),
                    ClothingColour.valueOf(tags.path("colour").asText()),
                    Pattern.valueOf(tags.path("pattern").asText()),
                    occasions.isEmpty() ? Set.of(Occasion.CASUAL) : occasions,
                    seasons.isEmpty() || seasons.contains(Season.ALL) ? Set.of(Season.ALL) : seasons,
                    Warmth.valueOf(tags.path("warmth").asText()), tags.path("rainReady").asBoolean(),
                    TagSource.AI, occasions.isEmpty() || !tags.path("confident").asBoolean()));
        } catch (IllegalArgumentException e) {
            log.warn("Photo tagging gave an unknown value");
            return Optional.empty();
        }
    }

    private static Optional<String> garmentType(String value) {
        String clean = value.replaceAll("\\p{Cntrl}", " ").strip();
        return clean.isEmpty() ? Optional.empty()
                : Optional.of(clean.substring(0, Math.min(clean.length(), GarmentTags.MAX_TYPE_LENGTH)).strip());
    }
}
