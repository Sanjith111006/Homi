package com.homi.common.config;

import com.homi.common.error.ErrorCode;
import com.homi.common.security.HouseholdContext;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.Arrays;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI document served at {@code /api/v1/openapi.json} (API.md §1.2, NFR-MAIN-02). */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";
    private static final String PROBLEM = "ProblemDetails";
    private static final String FIELD_ERROR = "FieldError";

    static {
        // The current user comes from the token, never from the request (AGENTS.md §8.2), so the
        // HouseholdContext controller parameter is not part of the contract.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(HouseholdContext.class);
    }

    /**
     * Every operation can fail with Problem Details (API.md §5.2), so each gets a {@code default}
     * error response with that schema; the frontend maps {@code code} and {@code fieldErrors}.
     */
    @Bean
    OpenApiCustomizer problemDetailsResponses() {
        return openApi -> {
            openApi.getComponents().addSchemas(FIELD_ERROR, new ObjectSchema()
                    .addProperty("field", new StringSchema())
                    .addProperty("code", new StringSchema())
                    .addProperty("message", new StringSchema())
                    .required(List.of("field", "code", "message")));
            openApi.getComponents().addSchemas(PROBLEM, new ObjectSchema()
                    .addProperty("type", new StringSchema())
                    .addProperty("title", new StringSchema())
                    .addProperty("status", new IntegerSchema())
                    .addProperty("detail", new StringSchema())
                    .addProperty("instance", new StringSchema())
                    .addProperty("code", new StringSchema()._enum(Arrays.stream(ErrorCode.values()).map(Enum::name).toList()))
                    .addProperty("requestId", new StringSchema())
                    .addProperty("fieldErrors", new ArraySchema().items(new Schema<>().$ref(FIELD_ERROR)))
                    .addProperty("retryAfterSeconds", new IntegerSchema())
                    .addProperty("current", new ObjectSchema())
                    .required(List.of("type", "title", "status", "detail", "instance", "code", "requestId")));
            ApiResponse problem = new ApiResponse().description("Error (Problem Details, API.md §5.2)")
                    .content(new Content().addMediaType("application/problem+json",
                            new MediaType().schema(new Schema<>().$ref(PROBLEM))));
            openApi.getPaths().values().forEach(path -> path.readOperations()
                    .forEach(operation -> operation.getResponses().addApiResponse("default", problem)));
        };
    }

    @Bean
    OpenAPI homiOpenApi() {
        return new OpenAPI()
                .info(new Info().title("HOMI API").version("v1"))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
