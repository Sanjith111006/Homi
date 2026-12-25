package com.homi.recipes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.pantry.application.Unit;
import com.homi.recipes.application.RecipeIdeaGenerator.Draft;
import com.homi.recipes.application.RecipeIdeaGenerator.IdeasUnavailableException;
import com.homi.recipes.application.RecipeIdeaGenerator.Prompt;
import com.homi.recipes.domain.Cuisine;
import com.homi.recipes.domain.Diet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** ADR 0032: the request sent to the provider and how its answers are read. Never calls it for real. */
class ClaudeRecipeIdeaGeneratorTest {

    private static final Prompt PROMPT = new Prompt("something light", MealType.DINNER, Diet.VEGETARIAN, 30,
            List.of("INDIAN"), List.of("Tomato (G)"), List.of("Tomato"), List.of(), List.of("Dal tadka"));
    private static final String RECIPE = """
            {"recipes":[{"name":"Tomato rice","description":"Rice with tomato.","cuisine":"INDIAN",
            "diet":"VEGAN","mealTypes":["DINNER"],"prepMinutes":25,"difficulty":"EASY","servings":2,
            "steps":["Cook."],"ingredients":[{"name":"Tomato","quantity":200,"unit":"G","isEssential":true}]}]}""";

    private final ObjectMapper json = new ObjectMapper();
    private MockRestServiceServer provider;
    private ClaudeRecipeIdeaGenerator generator;

    @BeforeEach
    void bind() {
        RestClient.Builder builder = RestClient.builder();
        provider = MockRestServiceServer.bindTo(builder).build();
        generator = new ClaudeRecipeIdeaGenerator(builder, "test-key", "test-model", json);
    }

    @Test
    void sendsTheKitchenAndReadsTheRecipes() throws Exception {
        provider.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "test-key"))
                .andExpect(jsonPath("$.model").value("test-model"))
                .andExpect(jsonPath("$.output_config.format.type").value("json_schema"))
                .andExpect(jsonPath("$.messages[0].content").value(json.writeValueAsString(PROMPT)))
                .andRespond(withSuccess(answer("end_turn", RECIPE), MediaType.APPLICATION_JSON));

        List<Draft> drafts = generator.suggest(PROMPT);

        assertThat(drafts).singleElement().satisfies(draft -> {
            assertThat(draft.name()).isEqualTo("Tomato rice");
            assertThat(draft.cuisine()).isEqualTo(Cuisine.INDIAN);
            assertThat(draft.ingredients()).singleElement().satisfies(line -> {
                assertThat(line.unit()).isEqualTo(Unit.G);
                assertThat(line.isEssential()).isTrue();
            });
        });
        provider.verify();
    }

    @Test
    void aRefusalOrCutOffAnswerIsNeverUsed() throws Exception {
        for (String reason : List.of("refusal", "max_tokens", "schema_enforcement_failed")) {
            bind();
            provider.expect(requestTo("https://api.anthropic.com/v1/messages"))
                    .andRespond(withSuccess(answer(reason, RECIPE), MediaType.APPLICATION_JSON));
            assertThatThrownBy(() -> generator.suggest(PROMPT))
                    .isInstanceOf(IdeasUnavailableException.class).hasMessageContaining(reason);
        }
    }

    @Test
    void unreadableRecipesAreUnavailable() throws Exception {
        provider.expect(requestTo("https://api.anthropic.com/v1/messages")).andRespond(
                withSuccess(answer("end_turn", RECIPE.replace("INDIAN", "MARTIAN")), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> generator.suggest(PROMPT)).isInstanceOf(IdeasUnavailableException.class);
    }

    @Test
    void providerErrorsAndTimeoutsAreUnavailableAndNeverMentionTheKey() {
        provider.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("bad test-key"));
        assertThatThrownBy(() -> generator.suggest(PROMPT))
                .isInstanceOf(IdeasUnavailableException.class).hasMessage("AI provider answered 401");

        bind();
        provider.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andRespond(withException(new IOException("timed out")));
        assertThatThrownBy(() -> generator.suggest(PROMPT)).isInstanceOf(IdeasUnavailableException.class);
    }

    private String answer(String stopReason, String text) throws Exception {
        return json.writeValueAsString(Map.of("stop_reason", stopReason, "content",
                List.of(Map.of("type", "thinking", "thinking", ""), Map.of("type", "text", "text", text))));
    }
}
