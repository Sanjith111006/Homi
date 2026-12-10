package com.homi.common.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import java.io.IOException;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** JSON conventions of API.md §2.2 that Spring Boot properties cannot express. */
@Configuration
public class JacksonConfig {

    /** Incoming strings are trimmed; strings empty after trimming mean {@code null} (API.md §2.2, §5.1). */
    @Bean
    Jackson2ObjectMapperBuilderCustomizer trimmingStrings() {
        SimpleModule module = new SimpleModule("homi-trimmed-strings");
        module.addDeserializer(String.class, new StringDeserializer() {
            @Override
            public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
                String value = super.deserialize(parser, context);
                if (value == null) {
                    return null;
                }
                String trimmed = value.strip();
                return trimmed.isEmpty() ? null : trimmed;
            }
        });
        return builder -> builder.modulesToInstall(modules -> modules.add(module));
    }
}
