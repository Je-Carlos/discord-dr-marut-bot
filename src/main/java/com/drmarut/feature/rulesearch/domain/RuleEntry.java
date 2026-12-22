package com.drmarut.feature.rulesearch.domain;

import java.util.List;

/** Read model of one catalog entry, as needed by explanation and Discord adapters. */
public record RuleEntry(
        String gameSystem,
        String entryType,
        String canonicalKey,
        String title,
        String summaryText,
        String sourceCitation,
        List<String> aliases
) {
    public RuleEntry {
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
    }
}
