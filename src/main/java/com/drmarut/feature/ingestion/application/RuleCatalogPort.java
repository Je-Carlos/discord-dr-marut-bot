package com.drmarut.feature.ingestion.application;

import com.drmarut.feature.ingestion.domain.ImportRunVersion;
import com.drmarut.feature.ingestion.domain.ImportedRuleEntry;

import java.util.List;

/** Persistence port for import runs and catalog entries. */
public interface RuleCatalogPort {

    long startRun(String gameSystem, String sourceName, String sourceVersion);

    void saveEntries(long runId, List<ImportedRuleEntry> entries);

    void completeRun(long runId, int itemCount);

    void failRun(long runId, String errorMessage);

    List<ImportRunVersion> latestSuccessfulRuns();
}
