package com.drmarut.feature.rulesearch.application;

import com.drmarut.feature.rulesearch.domain.RuleEntry;

import java.util.List;

/** Read port for the rules catalog. {@code gameSystem} may be {@code null} (all systems). */
public interface RuleEntryRepository {

    List<RuleEntry> findExact(String normalizedQuery, String slugQuery, String rawQuery, String gameSystem);

    List<RuleEntry> findByAlias(String normalizedQuery, String gameSystem);
}
