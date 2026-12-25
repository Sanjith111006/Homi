package com.homi.wardrobe.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingColour;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.GarmentTags;
import com.homi.wardrobe.domain.ImageFormats.Format;
import com.homi.wardrobe.domain.Occasion;
import com.homi.wardrobe.domain.Season;
import com.homi.wardrobe.domain.TagSource;
import com.homi.wardrobe.domain.Warmth;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** ADR 0032: the vision adapter against a fake Messages API. */
class ClaudeGarmentAnalyzerTest {

    private static final String TAGS = """
            {"garmentType":"Denim jacket","colour":"BLUE","pattern":"SOLID","occasions":["CASUAL"],
             "seasons":["WINTER","ALL"],"warmth":"MEDIUM","rainReady":false,"confident":true}""";

    private final ObjectMapper json = new ObjectMapper();
    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://vision.example");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final ClaudeGarmentAnalyzer analyzer = new ClaudeGarmentAnalyzer(builder, json, "test-key", "test-model");
    private final byte[] photo = PhotoPixels.toJpeg(new BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB));

    @Test
    void readsTheTagsAndSendsOnlyThePhotoAndCategory() throws Exception {
        server.expect(requestTo("https://vision.example/v1/messages"))
                .andExpect(header("x-api-key", "test-key"))
                .andExpect(jsonPath("$.model").value("test-model"))
                .andExpect(jsonPath("$.output_config.format.type").value("json_schema"))
                .andExpect(jsonPath("$.messages[0].content[1].text").value("Category: outerwear. Type: jacket"))
                .andExpect(content().string(not(containsString("household"))))
                .andRespond(withSuccess(answer("end_turn", TAGS), MediaType.APPLICATION_JSON));

        GarmentTags tags = analyzer.analyse(ClothingCategory.OUTERWEAR, Optional.of(ClothingType.JACKET), photo, Format.JPEG).orElseThrow();

        assertThat(tags.garmentType()).contains("Denim jacket");
        assertThat(tags.colour()).isEqualTo(ClothingColour.BLUE);
        assertThat(tags.occasions()).containsExactly(Occasion.CASUAL);
        assertThat(tags.seasons()).containsExactly(Season.ALL);
        assertThat(tags.warmth()).isEqualTo(Warmth.MEDIUM);
        assertThat(tags.source()).isEqualTo(TagSource.AI);
        assertThat(tags.needsReview()).isFalse();
        server.verify();
    }

    @Test
    void anUnusableAnswerIsNoAnswer() throws Exception {
        for (String body : List.of(answer("refusal", ""), answer("schema_enforcement_failed", "{\"colour\""),
                answer("end_turn", "not json"), answer("end_turn", TAGS.replace("BLUE", "TEAL")), "{}")) {
            server.reset();
            server.expect(requestTo("https://vision.example/v1/messages"))
                    .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
            assertThat(analyzer.analyse(ClothingCategory.TOP, Optional.empty(), photo, Format.JPEG)).isEmpty();
        }
        server.reset();
        server.expect(requestTo("https://vision.example/v1/messages")).andRespond(withServerError());
        assertThat(analyzer.analyse(ClothingCategory.TOP, Optional.empty(), photo, Format.JPEG)).isEmpty();
    }

    @Test
    void aPhotoThatCantBeReEncodedIsNeverSent() {
        assertThat(analyzer.analyse(ClothingCategory.TOP, Optional.empty(), "RIFF....WEBP".getBytes(), Format.WEBP)).isEmpty();
        server.verify();
    }

    private String answer(String stopReason, String text) throws Exception {
        return json.writeValueAsString(Map.of("stop_reason", stopReason, "content",
                List.of(Map.of("type", "thinking", "thinking", ""), Map.of("type", "text", "text", text))));
    }
}
