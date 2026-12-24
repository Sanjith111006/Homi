package com.homi.database;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.ClassPathResource;

/** DR-07, DATABASE.md §11.4: the demo household loads in dev and demo, and never in prod. */
class DemoDataProfileTest {

    @ParameterizedTest
    @CsvSource({"dev,true", "demo,true", "prod,false"})
    void demoHouseholdIsLoadedOnlyInDevAndDemo(String profile, boolean isLoaded) throws IOException {
        MutablePropertySources sources = new MutablePropertySources();
        for (String file : new String[] {"application-" + profile + ".yml", "application.yml"}) {
            new YamlPropertySourceLoader().load(file, new ClassPathResource(file)).forEach(sources::addLast);
        }
        String locations = new PropertySourcesPropertyResolver(sources).getProperty("spring.flyway.locations");

        assertThat(locations).contains("classpath:db/migration", "classpath:db/seed");
        assertThat(locations.contains("classpath:db/demo")).isEqualTo(isLoaded);
    }
}
