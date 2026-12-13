package com.drmarut.feature.rulesearch.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QueryNormalizerTest {

    @Test
    void removesAccentsAndCase() {
        assertThat(QueryNormalizer.normalize("Feitiço  PARALISIA")).isEqualTo("feitico paralisia");
    }

    @Test
    void turnsHyphenAndPunctuationIntoSpaces() {
        assertThat(QueryNormalizer.normalize("Off-Guard!")).isEqualTo("off guard");
    }

    @Test
    void collapsesWhitespaceAndHandlesNull() {
        assertThat(QueryNormalizer.normalize("  a   b ")).isEqualTo("a b");
        assertThat(QueryNormalizer.normalize(null)).isEmpty();
        assertThat(QueryNormalizer.normalize("   ")).isEmpty();
    }
}
