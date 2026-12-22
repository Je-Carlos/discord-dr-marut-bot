package com.drmarut.feature.ruleexplanation.application;

import com.drmarut.feature.ruleexplanation.domain.ExplainedRule;
import com.drmarut.feature.rulesearch.domain.RuleEntry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleExplanationServiceTest {

    private final RuleExplanationService service = new RuleExplanationService();

    @Test
    void explainsEntryWithTitleBodyAndCitation() {
        RuleEntry entry = new RuleEntry("PF2E", "condition", "condition/prone", "Prone",
                "You are lying on the ground.", "PF2E citation", List.of());

        ExplainedRule explained = service.explain(entry);

        assertThat(explained.title()).isEqualTo("Prone");
        assertThat(explained.body()).isEqualTo("You are lying on the ground.");
        assertThat(explained.citation()).isEqualTo("PF2E citation");
    }

    @Test
    void truncatesLongBodyToEmbedSafeLength() {
        RuleEntry entry = new RuleEntry("PF2E", "condition", "condition/x", "X",
                "a".repeat(10_000), "citation", List.of());

        ExplainedRule explained = service.explain(entry);

        assertThat(explained.body()).hasSizeLessThanOrEqualTo(3500).endsWith("…");
    }

    @Test
    void handlesMissingSummary() {
        RuleEntry entry = new RuleEntry("PF2E", "condition", "condition/x", "X",
                null, "citation", List.of());

        assertThat(service.explain(entry).body()).isEmpty();
    }
}
