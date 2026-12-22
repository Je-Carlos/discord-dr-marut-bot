package com.drmarut.feature.rulesearch.application;

import com.drmarut.feature.rulesearch.domain.RuleEntry;
import com.drmarut.feature.rulesearch.domain.SearchResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleSearchServiceTest {

    private static RuleEntry entry(String system, String title) {
        return new RuleEntry(system, "condition", system.toLowerCase() + "/" + title,
                title, "summary", "citation", List.of());
    }

    @Test
    void exactSingleMatchWinsWithoutAliasLookup() {
        FakeRepository repo = new FakeRepository(
                List.of(entry("PF2E", "Prone")), List.of(entry("PF2E", "Other")));
        RuleSearchService service = new RuleSearchService(repo);

        SearchResult result = service.search("Prone!", "PF2E");

        assertThat(result).isInstanceOfSatisfying(SearchResult.ExactMatch.class,
                exact -> assertThat(exact.entry().title()).isEqualTo("Prone"));
        assertThat(repo.aliasLookups).isZero();
        assertThat(repo.lastSystem).isEqualTo("PF2E");
        assertThat(repo.lastExactArgs).containsExactly("prone", "prone", "prone!");
    }

    @Test
    void exactMultipleMatchesAreAmbiguous() {
        FakeRepository repo = new FakeRepository(
                List.of(entry("PF2E", "Prone"), entry("MTG", "Prone")), List.of());
        RuleSearchService service = new RuleSearchService(repo);

        SearchResult result = service.search("prone", null);

        assertThat(result).isInstanceOfSatisfying(SearchResult.Ambiguous.class,
                ambiguous -> assertThat(ambiguous.candidates()).hasSize(2));
        assertThat(repo.aliasLookups).isZero();
    }

    @Test
    void fallsBackToAliasWhenNoExactMatch() {
        FakeRepository repo = new FakeRepository(
                List.of(), List.of(entry("PF2E", "Off-Guard")));
        RuleSearchService service = new RuleSearchService(repo);

        SearchResult result = service.search("down", null);

        assertThat(result).isInstanceOfSatisfying(SearchResult.ExactMatch.class,
                exact -> assertThat(exact.entry().title()).isEqualTo("Off-Guard"));
        assertThat(repo.aliasLookups).isEqualTo(1);
    }

    @Test
    void notFoundCarriesNormalizedQueryAndBlankSkipsRepository() {
        FakeRepository repo = new FakeRepository(List.of(), List.of());
        RuleSearchService service = new RuleSearchService(repo);

        assertThat(service.search("  Feitiço!! ", null))
                .isInstanceOfSatisfying(SearchResult.NotFound.class,
                        notFound -> assertThat(notFound.normalizedQuery()).isEqualTo("feitico"));
        assertThat(service.search("   ", null))
                .isInstanceOfSatisfying(SearchResult.NotFound.class,
                        notFound -> assertThat(notFound.normalizedQuery()).isEmpty());
        assertThat(repo.exactLookups).isEqualTo(1);
    }

    private static final class FakeRepository implements RuleEntryRepository {
        private final List<RuleEntry> exact;
        private final List<RuleEntry> alias;
        private int exactLookups;
        private int aliasLookups;
        private String lastSystem;
        private List<String> lastExactArgs = List.of();

        private FakeRepository(List<RuleEntry> exact, List<RuleEntry> alias) {
            this.exact = exact;
            this.alias = alias;
        }

        @Override
        public List<RuleEntry> findExact(String normalizedQuery, String slugQuery, String rawQuery,
                                         String gameSystem) {
            exactLookups++;
            lastSystem = gameSystem;
            lastExactArgs = List.of(normalizedQuery, slugQuery, rawQuery);
            return exact;
        }

        @Override
        public List<RuleEntry> findByAlias(String normalizedQuery, String gameSystem) {
            aliasLookups++;
            return alias;
        }
    }
}
