package com.drmarut.feature.ingestion.infra;

import com.drmarut.feature.ingestion.domain.ImportedRuleEntry;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@ActiveProfiles("test")
class JdbcRuleCatalogRepositoryIntegrationTest {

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
    private JdbcRuleCatalogRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTables() {
        jdbcTemplate.update("delete from rule_entries");
        jdbcTemplate.update("delete from rule_import_runs");
    }

    @Test
    void upsertsBySystemAndCanonicalKeyAndRecordsRunLifecycle() {
        ImportedRuleEntry entry = new ImportedRuleEntry("PF2E", "condition", "condition/prone",
                "Prone", "prone", List.of("prone alias"), "summary", "{\"a\":1}", "citation");

        long firstRun = repository.startRun("PF2E", "foundryvtt/pf2e", "v1");
        repository.saveEntries(firstRun, List.of(entry));
        repository.completeRun(firstRun, 1);

        long secondRun = repository.startRun("PF2E", "foundryvtt/pf2e", "v2");
        repository.saveEntries(secondRun, List.of(entry));

        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from rule_entries where game_system='PF2E'", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "select import_run_id from rule_entries", Long.class)).isEqualTo(secondRun);
        assertThat(jdbcTemplate.queryForObject(
                "select aliases[1] from rule_entries", String.class)).isEqualTo("prone alias");
        assertThat(jdbcTemplate.queryForObject(
                "select status || ':' || item_count from rule_import_runs where id=?",
                String.class, firstRun)).isEqualTo("SUCCESS:1");
        assertThat(repository.latestSuccessfulRuns())
                .extracting(v -> v.gameSystem() + "@" + v.sourceVersion())
                .containsExactly("PF2E@v1");
    }

    @Test
    void failRunStoresStatusAndTruncatedMessage() {
        long runId = repository.startRun("PF2E", "foundryvtt/pf2e", "v1");

        repository.failRun(runId, "x".repeat(5000));

        assertThat(jdbcTemplate.queryForObject(
                "select status from rule_import_runs where id=?", String.class, runId)).isEqualTo("FAILED");
        assertThat(jdbcTemplate.queryForObject(
                "select length(error_message) from rule_import_runs where id=?",
                Integer.class, runId)).isEqualTo(1024);
    }
}
