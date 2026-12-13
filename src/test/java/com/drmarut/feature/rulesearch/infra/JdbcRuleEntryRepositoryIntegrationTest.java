package com.drmarut.feature.rulesearch.infra;

import com.drmarut.feature.rulesearch.domain.RuleEntry;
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
class JdbcRuleEntryRepositoryIntegrationTest {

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
    private JdbcRuleEntryRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long runId;

    @BeforeEach
    void cleanAndSeed() {
        jdbcTemplate.update("delete from rule_entries");
        jdbcTemplate.update("delete from rule_import_runs");
        runId = jdbcTemplate.queryForObject(
                "insert into rule_import_runs(game_system, source_name, source_version, status) "
                        + "values ('PF2E','fake','v1','SUCCESS') returning id", Long.class);
        insert("PF2E", "condition/prone", "Prone", "prone", List.of("down"));
        insert("MTG", "rules/prone", "Prone", "prone", List.of());
        insert("PF2E", "condition/off-guard", "Different Title", "different title", List.of());
    }

    @Test
    void exactMatchSpansSystemsUnlessFiltered() {
        assertThat(repository.findExact("prone", "prone", "prone", null)).hasSize(2);
        assertThat(repository.findExact("prone", "prone", "prone", "PF2E"))
                .extracting(RuleEntry::title).containsExactly("Prone");
    }

    @Test
    void exactMatchUsesCanonicalKeySlugSuffix() {
        assertThat(repository.findExact("off guard", "off-guard", "off-guard", "PF2E"))
                .extracting(RuleEntry::canonicalKey).containsExactly("condition/off-guard");
    }

    @Test
    void aliasMatchReturnsEntryWithAliases() {
        List<RuleEntry> found = repository.findByAlias("down", null);

        assertThat(found).hasSize(1);
        assertThat(found.get(0).aliases()).containsExactly("down");
    }

    private void insert(String system, String canonicalKey, String title, String normalized,
                        List<String> aliases) {
        jdbcTemplate.update(
                "insert into rule_entries(game_system, entry_type, canonical_key, title, normalized_title, "
                        + "aliases, summary_text, raw_payload, source_citation, import_run_id) "
                        + "values (?, 'condition', ?, ?, ?, ?::text[], 'summary', '{}'::jsonb, 'citation', ?)",
                system, canonicalKey, title, normalized,
                "{" + String.join(",", aliases) + "}", runId);
    }
}
