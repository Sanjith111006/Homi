package com.homi.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for backend integration tests (ARCHITECTURE.md §16.1): the full application with real
 * module wiring and security, MockMvc, a throwaway PostgreSQL 16 with every migration applied, and
 * a movable fixed clock. Tests create their own data through {@link TestApi}; they never rely on
 * seed or demo data, and they use unique emails so they do not interfere with each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(IntegrationTest.FixedClockConfig.class)
public abstract class IntegrationTest {

    /** A fixed start instant; individual tests move the clock forward as needed. */
    public static final Instant START = Instant.parse("2026-12-10T08:00:00Z");

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withInitScript("db/test-create-roles.sql");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void migrateAsContainerUser(DynamicPropertyRegistry registry) {
        registry.add("spring.flyway.user", POSTGRES::getUsername);
        registry.add("spring.flyway.password", POSTGRES::getPassword);
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected TestApi api;

    @BeforeEach
    void resetClock() {
        clock.set(START);
    }

    @TestConfiguration
    static class FixedClockConfig {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(START);
        }

        @Bean
        TestApi testApi(MockMvc mvc, ObjectMapper objectMapper) {
            return new TestApi(mvc, objectMapper);
        }
    }
}
