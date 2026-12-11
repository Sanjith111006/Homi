package com.homi.wardrobe.application;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Chooses the {@link ImageStorage} adapter (ARCHITECTURE.md §11.1, D5 / ADR 0011): Cloudinary when
 * {@code CLOUDINARY_URL} is set, otherwise local files. The {@code demo} and {@code prod} profiles
 * refuse to start without it (API.md §13.1), like push notifications.
 */
@Configuration
class ImageStorageConfig {

    private static final Set<String> PROFILES_REQUIRING_CLOUDINARY = Set.of("demo", "prod");
    private static final Logger log = LoggerFactory.getLogger(ImageStorageConfig.class);

    @Bean
    ImageStorage imageStorage(@Value("${homi.images.cloudinary-url:${CLOUDINARY_URL:}}") String cloudinaryUrl,
                              @Value("${homi.images.local-dir:${java.io.tmpdir}/homi-images}") String localDir,
                              Environment environment, Clock clock) {
        if (cloudinaryUrl != null && !cloudinaryUrl.isBlank()) {
            log.info("Wardrobe photos are stored in Cloudinary");
            return new CloudinaryImageStorage(cloudinaryUrl, clock);
        }
        if (environment.acceptsProfiles(Profiles.of(PROFILES_REQUIRING_CLOUDINARY.toArray(String[]::new)))) {
            throw new IllegalStateException("CLOUDINARY_URL must be set in demo and prod (API.md §13.1)");
        }
        log.info("CLOUDINARY_URL is not set: wardrobe photos are stored on the local disk");
        return new LocalImageStorage(Path.of(localDir));
    }

    /** Serves local photos under {@code /dev-images/} when the local adapter is in use. */
    @Bean
    WebMvcConfigurer devImages(ImageStorage storage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                if (storage instanceof LocalImageStorage local) {
                    String location = local.root().toUri().toString();
                    registry.addResourceHandler(LocalImageStorage.URL_PREFIX + "**")
                            .addResourceLocations(location.endsWith("/") ? location : location + "/");
                }
            }
        };
    }
}
