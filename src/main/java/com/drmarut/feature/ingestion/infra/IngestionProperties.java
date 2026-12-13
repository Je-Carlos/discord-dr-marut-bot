package com.drmarut.feature.ingestion.infra;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "drmarut.ingestion")
public record IngestionProperties(
        String pf2eRoot
) {
}
