package com.drmarut.feature.ingestion.infra;

import com.drmarut.feature.ingestion.domain.ImportedRuleEntry;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Pf2eFoundryImporterTest {

    private final Pf2eFoundryImporter importer = new Pf2eFoundryImporter(
            Path.of(getClass().getResource("/fixtures/pf2e/en.json").getPath()));

    @Test
    void importsFixtureConditionsWithCleanedSummaryAndRawPayload() throws Exception {
        Path dir = Path.of(getClass().getResource("/fixtures/pf2e/conditions").toURI());

        List<ImportedRuleEntry> entries = importer.importFrom(dir, "abc123");

        assertThat(entries).extracting(ImportedRuleEntry::canonicalKey)
                .containsExactly("condition/concealed", "condition/dying",
                        "condition/paralyzed", "condition/sickened");

        ImportedRuleEntry paralyzed = entries.get(2);
        assertThat(paralyzed.gameSystem()).isEqualTo("PF2E");
        assertThat(paralyzed.entryType()).isEqualTo("condition");
        assertThat(paralyzed.title()).isEqualTo("Paralyzed");
        assertThat(paralyzed.normalizedTitle()).isEqualTo("paralyzed");
        assertThat(paralyzed.summaryText())
                .contains("frozen in place")
                .contains("Off-Guard")
                .contains("Recall Knowledge")
                .doesNotContain("<p>")
                .doesNotContain("@UUID");
        assertThat(paralyzed.rawPayload()).contains("@UUID");
        assertThat(paralyzed.sourceCitation())
                .contains("Pathfinder Player Core")
                .contains("foundryvtt/pf2e @abc123");

        ImportedRuleEntry dying = entries.get(1);
        assertThat(dying.summaryText()).contains("Wounded 1").doesNotContain("@UUID");

        ImportedRuleEntry concealed = entries.get(0);
        assertThat(concealed.summaryText())
                .contains("flat check")
                .doesNotContain("showDC")
                .doesNotContain("flat|")
                .doesNotContain("@Check");

        ImportedRuleEntry sickened = entries.get(3);
        assertThat(sickened.summaryText())
                .contains("You feel ill")
                .contains("status penalty")
                .doesNotContain("@Localize")
                .isNotEqualTo("rules");
    }

    @Test
    void rejectsEmptyDirectory(@org.junit.jupiter.api.io.TempDir Path emptyDir) {
        assertThatThrownBy(() -> importer.importFrom(emptyDir, "abc123"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no PF2E entries");
    }

    @Test
    void rejectsMissingDirectory() {
        assertThatThrownBy(() -> importer.importFrom(Path.of("no-such-dir"), "abc123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no-such-dir");
    }
}
