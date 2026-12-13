package com.drmarut.feature.rulesearch.infra;

import com.drmarut.feature.rulesearch.application.RuleEntryRepository;
import com.drmarut.feature.rulesearch.domain.RuleEntry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.util.Arrays;
import java.util.List;

@Repository
public class JdbcRuleEntryRepository implements RuleEntryRepository {

    private static final int MAX_CANDIDATES = 5;

    private static final String COLUMNS =
            "game_system, entry_type, canonical_key, title, summary_text, source_citation, aliases";

    private static final RowMapper<RuleEntry> MAPPER = (rs, rowNum) -> {
        Array aliasesArray = rs.getArray("aliases");
        List<String> aliases = aliasesArray == null
                ? List.of()
                : Arrays.asList((String[]) aliasesArray.getArray());
        return new RuleEntry(
                rs.getString("game_system"),
                rs.getString("entry_type"),
                rs.getString("canonical_key"),
                rs.getString("title"),
                rs.getString("summary_text"),
                rs.getString("source_citation"),
                aliases);
    };

    private final JdbcTemplate jdbcTemplate;

    public JdbcRuleEntryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<RuleEntry> findExact(String normalizedQuery, String slugQuery, String rawQuery,
                                     String gameSystem) {
        return jdbcTemplate.query(
                "select " + COLUMNS + " from rule_entries "
                        + "where (?::varchar is null or game_system = ?) "
                        + "and (normalized_title = ? or canonical_key = ? or canonical_key = ? "
                        + "or canonical_key like '%/' || ?) "
                        + "order by normalized_title limit ?",
                MAPPER, gameSystem, gameSystem, normalizedQuery, rawQuery, slugQuery, slugQuery,
                MAX_CANDIDATES);
    }

    @Override
    public List<RuleEntry> findByAlias(String normalizedQuery, String gameSystem) {
        return jdbcTemplate.query(
                "select " + COLUMNS + " from rule_entries "
                        + "where (?::varchar is null or game_system = ?) "
                        + "and aliases @> array[?]::text[] "
                        + "order by normalized_title limit ?",
                MAPPER, gameSystem, gameSystem, normalizedQuery, MAX_CANDIDATES);
    }
}
