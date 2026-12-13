package com.drmarut.feature.ingestion.domain;

import java.nio.file.Path;
import java.util.List;

/** Contract for deterministic, auditable rule importers (one per source). */
public interface RuleSourceImporter {

    /** {@link GameSystem} name, e.g. {@code "PF2E"}. */
    String gameSystem();

    /** Stable source identifier stored on the import run, e.g. {@code "foundryvtt/pf2e"}. */
    String sourceName();

    List<ImportedRuleEntry> importFrom(Path sourceDirectory, String sourceVersion);
}
