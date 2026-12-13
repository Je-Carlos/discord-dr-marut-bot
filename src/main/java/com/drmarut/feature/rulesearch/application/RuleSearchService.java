package com.drmarut.feature.rulesearch.application;

import com.drmarut.feature.rulesearch.domain.QueryNormalizer;
import com.drmarut.feature.rulesearch.domain.RuleEntry;
import com.drmarut.feature.rulesearch.domain.SearchResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class RuleSearchService {

    private final RuleEntryRepository repository;

    public RuleSearchService(RuleEntryRepository repository) {
        this.repository = repository;
    }

    /**
     * Cascade: exact (canonical key / normalized title) first, then aliases.
     * Ambiguity is reported to the caller instead of guessing a winner.
     */
    public SearchResult search(String query, String gameSystem) {
        String normalized = QueryNormalizer.normalize(query);
        if (normalized.isEmpty()) {
            return new SearchResult.NotFound(normalized);
        }
        String slug = normalized.replace(' ', '-');
        String raw = query.strip().toLowerCase(Locale.ROOT);

        List<RuleEntry> exact = repository.findExact(normalized, slug, raw, gameSystem);
        if (!exact.isEmpty()) {
            return toResult(exact, normalized);
        }
        return toResult(repository.findByAlias(normalized, gameSystem), normalized);
    }

    private static SearchResult toResult(List<RuleEntry> matches, String normalized) {
        if (matches.size() == 1) {
            return new SearchResult.ExactMatch(matches.get(0));
        }
        if (matches.size() > 1) {
            return new SearchResult.Ambiguous(matches);
        }
        return new SearchResult.NotFound(normalized);
    }
}
