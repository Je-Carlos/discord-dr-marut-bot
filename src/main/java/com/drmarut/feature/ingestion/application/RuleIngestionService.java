package com.drmarut.feature.ingestion.application;

import com.drmarut.feature.ingestion.domain.ImportRunVersion;
import com.drmarut.feature.ingestion.domain.ImportedRuleEntry;
import com.drmarut.feature.ingestion.domain.RuleSourceImporter;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

@Service
public class RuleIngestionService {

    private final RuleCatalogPort catalog;

    public RuleIngestionService(RuleCatalogPort catalog) {
        this.catalog = catalog;
    }

    public int runImport(RuleSourceImporter importer, Path sourceDirectory, String sourceVersion) {
        long runId = catalog.startRun(importer.gameSystem(), importer.sourceName(), sourceVersion);
        try {
            List<ImportedRuleEntry> entries = importer.importFrom(sourceDirectory, sourceVersion);
            catalog.saveEntries(runId, entries);
            catalog.completeRun(runId, entries.size());
            return entries.size();
        } catch (RuntimeException e) {
            catalog.failRun(runId, e.getMessage());
            throw e;
        }
    }

    public List<ImportRunVersion> latestSuccessfulRuns() {
        return catalog.latestSuccessfulRuns();
    }
}
