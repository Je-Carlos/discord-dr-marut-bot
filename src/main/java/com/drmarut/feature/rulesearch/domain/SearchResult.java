package com.drmarut.feature.rulesearch.domain;

import java.util.List;

/** Closed outcome of a rule search: the search never invents a match. */
public sealed interface SearchResult permits SearchResult.ExactMatch, SearchResult.Ambiguous, SearchResult.NotFound {

    record ExactMatch(RuleEntry entry) implements SearchResult {
    }

    record Ambiguous(List<RuleEntry> candidates) implements SearchResult {
        public Ambiguous {
            candidates = List.copyOf(candidates);
        }
    }

    record NotFound(String normalizedQuery) implements SearchResult {
    }
}
