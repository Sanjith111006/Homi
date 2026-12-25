package com.homi.recipes.application;

import java.time.Duration;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Recipe ideas are on only when {@code AI_ENABLED} is true and {@code AI_API_KEY} is set (API.md
 * §13.1). Otherwise the endpoint answers {@code 503} and the app shows its own recipes.
 */
@Configuration
class RecipeIdeasConfig {

    private static final Logger log = LoggerFactory.getLogger(RecipeIdeasConfig.class);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    /** Writing several full recipes takes much longer than the other outside calls. */
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(90);

    @Bean
    RecipeIdeaGenerator recipeIdeaGenerator(@Value("${homi.ai.enabled:false}") boolean enabled,
            @Value("${homi.ai.api-key:}") String apiKey, @Value("${homi.ai.model:}") String model,
            ObjectMapper json) {
        if (!enabled || apiKey.isBlank()) {
            log.info("AI recipe ideas are off: AI_ENABLED or AI_API_KEY is not set");
            return prompt -> {
                throw new RecipeIdeaGenerator.IdeasUnavailableException("AI recipe ideas are not set up");
            };
        }
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(CONNECT_TIMEOUT);
        requests.setReadTimeout(READ_TIMEOUT);
        return new ClaudeRecipeIdeaGenerator(RestClient.builder().requestFactory(requests), apiKey.strip(),
                model.isBlank() ? ClaudeRecipeIdeaGenerator.DEFAULT_MODEL : model.strip(), json);
    }
}
