package com.drmarut.feature.ingestion.infra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@ActiveProfiles("test")
class RulesCatalogV2IntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("drmarut.discord.enabled", () -> "false");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTables() {
        jdbcTemplate.update("delete from rule_entries");
        jdbcTemplate.update("delete from rule_import_runs");
    }

    @Test
    void rejectsDuplicateSystemAndCanonicalKey() {
        long runId = insertRun();

        insertEntry(runId, "PF2E", "condition/paralyzed");

        assertThatThrownBy(() -> insertEntry(runId, "PF2E", "condition/paralyzed"))
                .satisfies(e -> {
                    Throwable cause = e;
                    while (cause.getCause() != null) {
                        cause = cause.getCause();
                    }
                    assertThat(cause.getMessage()).contains("uq_rule_entries_system_key");
                });
    }

    @Test
    void allowsSameCanonicalKeyInAnotherSystem() {
        long runId = insertRun();

        insertEntry(runId, "PF2E", "condition/paralyzed");
        insertEntry(runId, "MTG", "condition/paralyzed");

        assertThat(jdbcTemplate.queryForObject("select count(*) from rule_entries", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void rejectsUnknownImportRunStatus() {
        assertThatThrownBy(() -> jdbcTemplate.update(
                "insert into rule_import_runs(game_system, source_name, source_version, status) values ('PF2E','x','y','DONE')"))
                .hasMessageContaining("chk_rule_import_runs_status");
    }

    private long insertRun() {
        return jdbcTemplate.queryForObject(
                "insert into rule_import_runs(game_system, source_name, source_version, status) "
                        + "values ('PF2E','foundryvtt/pf2e','abc123','RUNNING') returning id",
                Long.class);
    }

    private void insertEntry(long runId, String system, String canonicalKey) {
        jdbcTemplate.update(
                "insert into rule_entries(game_system, entry_type, canonical_key, title, normalized_title, "
                        + "aliases, summary_text, raw_payload, source_citation, import_run_id) "
                        + "values (?, 'condition', ?, ?, ?, ARRAY['paralyzed']::text[], 'summary', '{}'::jsonb, 'citation', ?)",
                system, canonicalKey, "Paralyzed", "paralyzed", runId);
    }
}
