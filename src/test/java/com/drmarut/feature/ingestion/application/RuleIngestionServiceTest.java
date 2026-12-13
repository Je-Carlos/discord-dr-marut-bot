package com.drmarut.feature.ingestion.application;

import com.drmarut.feature.ingestion.domain.ImportRunVersion;
import com.drmarut.feature.ingestion.domain.ImportedRuleEntry;
import com.drmarut.feature.ingestion.domain.RuleSourceImporter;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuleIngestionServiceTest {

    @Test
    void recordsSuccessfulRunAndReturnsItemCount() {
        RecordingPort port = new RecordingPort();
        RuleIngestionService service = new RuleIngestionService(port);
        RuleSourceImporter importer = importerReturning(List.of(entry("condition/prone")));

        int count = service.runImport(importer, Path.of("anywhere"), "v1");

        assertThat(count).isEqualTo(1);
        assertThat(port.events).containsExactly("start:PF2E:fake:v1", "save:1", "complete:1");
    }

    @Test
    void marksRunFailedAndRethrowsWhenImporterFails() {
        RecordingPort port = new RecordingPort();
        RuleIngestionService service = new RuleIngestionService(port);
        RuleSourceImporter failing = importerThrowing(new IllegalStateException("boom"));

        assertThatThrownBy(() -> service.runImport(failing, Path.of("anywhere"), "v1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");
        assertThat(port.events).containsExactly("start:PF2E:fake:v1", "fail:boom");
    }

    private static RuleSourceImporter importerReturning(List<ImportedRuleEntry> entries) {
        return new RuleSourceImporter() {
            @Override
            public String gameSystem() {
                return "PF2E";
            }

            @Override
            public String sourceName() {
                return "fake";
            }

            @Override
            public List<ImportedRuleEntry> importFrom(Path dir, String version) {
                return entries;
            }
        };
    }

    private static RuleSourceImporter importerThrowing(RuntimeException error) {
        return new RuleSourceImporter() {
            @Override
            public String gameSystem() {
                return "PF2E";
            }

            @Override
            public String sourceName() {
                return "fake";
            }

            @Override
            public List<ImportedRuleEntry> importFrom(Path dir, String version) {
                throw error;
            }
        };
    }

    private static ImportedRuleEntry entry(String canonicalKey) {
        return new ImportedRuleEntry("PF2E", "condition", canonicalKey, "Prone", "prone",
                List.of(), "summary", "{}", "citation");
    }

    private static final class RecordingPort implements RuleCatalogPort {
        private final List<String> events = new ArrayList<>();

        @Override
        public long startRun(String gameSystem, String sourceName, String sourceVersion) {
            events.add("start:" + gameSystem + ":" + sourceName + ":" + sourceVersion);
            return 7L;
        }

        @Override
        public void saveEntries(long runId, List<ImportedRuleEntry> entries) {
            events.add("save:" + entries.size());
        }

        @Override
        public void completeRun(long runId, int itemCount) {
            events.add("complete:" + itemCount);
        }

        @Override
        public void failRun(long runId, String errorMessage) {
            events.add("fail:" + errorMessage);
        }

        @Override
        public List<ImportRunVersion> latestSuccessfulRuns() {
            return List.of();
        }
    }
}
