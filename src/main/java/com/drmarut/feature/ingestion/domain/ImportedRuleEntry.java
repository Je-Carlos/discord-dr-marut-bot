package com.drmarut.feature.ingestion.domain;

import java.util.List;

/**
 * One entry produced by a {@link RuleSourceImporter}, before persistence.
 * {@code canonicalKey} is importer-defined and unique per {@code gameSystem}
 * (PF2e: {@code "<type>/<filename-slug>"}; MTG rules later: the rule number).
 */
public record ImportedRuleEntry(
        String gameSystem,
        String entryType,
        String canonicalKey,
        String title,
        String normalizedTitle,
        List<String> aliases,
        String summaryText,
        String rawPayload,
        String sourceCitation
) {
    public ImportedRuleEntry {
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
    }
}
