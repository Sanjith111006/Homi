package com.homi.database;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Starts the application context against a throwaway PostgreSQL 16 (ARCHITECTURE.md §16.1), so
 * every Flyway migration and seed runs exactly as in production. One container is shared by all
 * test classes (it lives as long as the cached Spring context); Testcontainers' Ryuk removes it
 * when the JVM exits. Person 2's shared test base class can replace this once {@code support/} exists.
 */
@SpringBootTest
public abstract class PostgresIntegrationTest {

    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withInitScript("db/test-create-roles.sql");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void migrateAsContainerUser(DynamicPropertyRegistry registry) {
        registry.add("spring.flyway.user", POSTGRES::getUsername);
        registry.add("spring.flyway.password", POSTGRES::getPassword);
    }
}
