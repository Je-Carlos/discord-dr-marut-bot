package com.drmarut.feature.ingestion.infra;

import com.drmarut.feature.ingestion.application.RuleCatalogPort;
import com.drmarut.feature.ingestion.domain.ImportRunVersion;
import com.drmarut.feature.ingestion.domain.ImportedRuleEntry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class JdbcRuleCatalogRepository implements RuleCatalogPort {

    private static final int MAX_ERROR_LENGTH = 1024;

    private static final String UPSERT_SQL = """
            insert into rule_entries(game_system, entry_type, canonical_key, title, normalized_title,
                    aliases, summary_text, raw_payload, source_citation, import_run_id)
            values (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?)
            on conflict (game_system, canonical_key) do update set
                entry_type = excluded.entry_type,
                title = excluded.title,
                normalized_title = excluded.normalized_title,
                aliases = excluded.aliases,
                summary_text = excluded.summary_text,
                raw_payload = excluded.raw_payload,
                source_citation = excluded.source_citation,
                import_run_id = excluded.import_run_id
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcRuleCatalogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public long startRun(String gameSystem, String sourceName, String sourceVersion) {
        return jdbcTemplate.queryForObject(
                "insert into rule_import_runs(game_system, source_name, source_version, status) "
                        + "values (?, ?, ?, 'RUNNING') returning id",
                Long.class, gameSystem, sourceName, sourceVersion);
    }

    @Override
    public void saveEntries(long runId, List<ImportedRuleEntry> entries) {
        if (entries.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate(UPSERT_SQL, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                ImportedRuleEntry e = entries.get(i);
                ps.setString(1, e.gameSystem());
                ps.setString(2, e.entryType());
                ps.setString(3, e.canonicalKey());
                ps.setString(4, e.title());
                ps.setString(5, e.normalizedTitle());
                Array aliases = ps.getConnection()
                        .createArrayOf("text", e.aliases().toArray(new String[0]));
                ps.setArray(6, aliases);
                ps.setString(7, e.summaryText());
                ps.setString(8, e.rawPayload());
                ps.setString(9, e.sourceCitation());
                ps.setLong(10, runId);
            }

            @Override
            public int getBatchSize() {
                return entries.size();
            }
        });
    }

    @Override
    public void completeRun(long runId, int itemCount) {
        jdbcTemplate.update(
                "update rule_import_runs set status='SUCCESS', item_count=?, error_message=null where id=?",
                itemCount, runId);
    }

    @Override
    public void failRun(long runId, String errorMessage) {
        String message = errorMessage == null ? "unknown error" : errorMessage;
        if (message.length() > MAX_ERROR_LENGTH) {
            message = message.substring(0, MAX_ERROR_LENGTH);
        }
        jdbcTemplate.update(
                "update rule_import_runs set status='FAILED', error_message=? where id=?",
                message, runId);
    }

    @Override
    public List<ImportRunVersion> latestSuccessfulRuns() {
        return jdbcTemplate.query("""
                select distinct on (game_system) game_system, source_name, source_version, synced_at
                from rule_import_runs
                where status = 'SUCCESS'
                order by game_system, synced_at desc
                """, (rs, rowNum) -> new ImportRunVersion(
                rs.getString("game_system"),
                rs.getString("source_name"),
                rs.getString("source_version"),
                rs.getObject("synced_at", OffsetDateTime.class).toInstant()));
    }
}
