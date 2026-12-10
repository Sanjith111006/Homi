package com.homi.database;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * The demo household script (DR-07, DATABASE.md §11.4). The test context runs without the dev and
 * demo profiles, so Flyway has not loaded it; each test runs it inside a rolled-back transaction.
 */
@Transactional
class DemoHouseholdIntegrationTest extends PostgresIntegrationTest {

    private static final String DEMO_HOUSEHOLD = "de000000-0000-4000-8000-000000000001";

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void loadDemoHousehold() throws IOException {
        jdbc.execute(demoScript());
    }

    @Test
    void isNotLoadedWithoutTheDevOrDemoProfile() {
        Integer applied = jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE script LIKE '%demo_household%'", Integer.class);
        assertThat(applied).isZero();
    }

    @Test
    void hasThreeFictionalMembersWithOneOwner() {
        List<Map<String, Object>> members = jdbc.queryForList("""
                SELECT u.email, m.role FROM household_members AS m JOIN users AS u ON u.id = m.user_id
                WHERE m.household_id = ?::uuid""", DEMO_HOUSEHOLD);

        assertThat(members).hasSize(3);
        assertThat(members).allSatisfy(row -> assertThat((String) row.get("email")).endsWith("@example.com"));
        assertThat(members).filteredOn(row -> "OWNER".equals(row.get("role"))).hasSize(1);
    }

    @Test
    void demoUsersCannotSignInWithACommittedPassword() {
        List<String> hashes = jdbc.queryForList(
                "SELECT password_hash FROM users WHERE email LIKE '%.demo@example.com'", String.class);

        assertThat(hashes).hasSize(3).allSatisfy(hash -> assertThat(hash).startsWith("!"));
    }

    @Test
    void pantryHasItemsExpiringTomorrowAnExpiredBatchAndLowAndOutOfStockItems() {
        assertThat(count("""
                SELECT count(*) FROM pantry_batches
                WHERE household_id = ?::uuid AND expiry_date = CURRENT_DATE + 1 AND quantity > 0""")).isGreaterThanOrEqualTo(2);
        assertThat(count("""
                SELECT count(*) FROM pantry_batches
                WHERE household_id = ?::uuid AND expiry_date < CURRENT_DATE AND quantity > 0""")).isGreaterThanOrEqualTo(1);
        assertThat(count("""
                SELECT count(*) FROM pantry_items AS p
                WHERE p.household_id = ?::uuid
                  AND (SELECT coalesce(sum(b.quantity), 0) FROM pantry_batches AS b WHERE b.pantry_item_id = p.id)
                      BETWEEN 0.001 AND p.low_stock_threshold""")).isGreaterThanOrEqualTo(1);
        assertThat(count("""
                SELECT count(*) FROM pantry_items WHERE household_id = ?::uuid AND out_of_stock_since IS NOT NULL""")).isGreaterThanOrEqualTo(1);
    }

    @Test
    void coversTheOtherJourneys() {
        assertThat(count("SELECT count(*) FROM meal_plans WHERE household_id = ?::uuid AND status = 'PLANNED' AND planned_date = CURRENT_DATE"))
                .as("J2 tonight's meal").isOne();
        assertThat(count("SELECT count(*) FROM shopping_items WHERE household_id = ?::uuid AND NOT bought"))
                .as("J3 open shopping items").isGreaterThanOrEqualTo(3);
        assertThat(count("""
                SELECT count(DISTINCT parent_task_id) FROM tasks
                WHERE household_id = ?::uuid AND parent_task_id IS NOT NULL
                GROUP BY parent_task_id HAVING bool_or(status = 'DONE') AND bool_or(status = 'PENDING')"""))
                .as("J4 laundry mid-way").isOne();
        assertThat(count("SELECT count(*) FROM chore_occurrences WHERE household_id = ?::uuid AND status = 'MISSED'"))
                .as("J5 missed chore").isGreaterThanOrEqualTo(1);
        assertThat(count("SELECT count(*) FROM devices WHERE household_id = ?::uuid"))
                .as("J6 devices").isGreaterThanOrEqualTo(3);
        assertThat(count("""
                SELECT count(DISTINCT category) FROM clothing_items
                WHERE household_id = ?::uuid AND category IN ('TOP', 'BOTTOM', 'FOOTWEAR')"""))
                .as("J7 enough wardrobe categories for an outfit").isEqualTo(3);
        assertThat(count("""
                SELECT count(*) FROM tasks
                WHERE household_id = ?::uuid AND parent_task_id IS NULL AND status = 'PENDING' AND due_date < CURRENT_DATE"""))
                .as("J8 missed task").isGreaterThanOrEqualTo(1);
    }

    @Test
    void canBeRunAgainAndResetsTheHousehold() throws IOException {
        jdbc.update("UPDATE households SET name = 'Changed by a demo user' WHERE id = ?::uuid", DEMO_HOUSEHOLD);

        jdbc.execute(demoScript());

        assertThat(jdbc.queryForObject("SELECT name FROM households WHERE id = ?::uuid", String.class, DEMO_HOUSEHOLD))
                .isEqualTo("The Demo Home");
        assertThat(count("SELECT count(*) FROM household_members WHERE household_id = ?::uuid")).isEqualTo(3);
    }

    /** Flyway runs repeatable scripts alphabetically by name, so the demo must sort after the seeds it uses. */
    @Test
    void runsAfterTheSeedScripts() throws IOException {
        var resolver = new org.springframework.core.io.support.PathMatchingResourcePatternResolver();
        List<String> seeds = java.util.Arrays.stream(resolver.getResources("classpath:db/seed/R__*.sql"))
                .map(org.springframework.core.io.Resource::getFilename).toList();
        List<String> demos = java.util.Arrays.stream(resolver.getResources("classpath:db/demo/R__*.sql"))
                .map(org.springframework.core.io.Resource::getFilename).toList();

        assertThat(seeds).isNotEmpty();
        assertThat(demos).isNotEmpty().allSatisfy(demo -> assertThat(seeds)
                .allSatisfy(seed -> assertThat(demo.toLowerCase()).isGreaterThan(seed.toLowerCase())));
    }

    private int count(String sql) {
        List<Integer> rows = jdbc.queryForList(sql, Integer.class, DEMO_HOUSEHOLD);
        return rows.isEmpty() ? 0 : rows.getFirst();
    }

    private static String demoScript() throws IOException {
        return new ClassPathResource("db/demo/R__zz_demo_household.sql").getContentAsString(StandardCharsets.UTF_8);
    }
}
