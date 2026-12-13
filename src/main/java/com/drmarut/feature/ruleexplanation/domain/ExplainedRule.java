package com.drmarut.feature.ruleexplanation.domain;

/** User-facing explanation of one matched rule: short body plus traceable citation. */
public record ExplainedRule(
        String title,
        String body,
        String citation
) {
}
