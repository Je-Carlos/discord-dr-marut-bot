package com.drmarut.feature.ingestion.domain;

import java.time.Instant;

/** Latest successful import for a game system (shown by {@code /help}). */
public record ImportRunVersion(
        String gameSystem,
        String sourceName,
        String sourceVersion,
        Instant syncedAt
) {
}
