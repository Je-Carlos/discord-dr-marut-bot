package com.drmarut.feature.ruleexplanation.application;

import com.drmarut.feature.ruleexplanation.domain.ExplainedRule;
import com.drmarut.feature.rulesearch.domain.RuleEntry;
import org.springframework.stereotype.Service;

@Service
public class RuleExplanationService {

    /** Discord embed descriptions cap at 4096 chars; leave room for title/footer. */
    static final int MAX_BODY_LENGTH = 3500;

    public ExplainedRule explain(RuleEntry entry) {
        String body = entry.summaryText() == null ? "" : entry.summaryText();
        if (body.length() > MAX_BODY_LENGTH) {
            body = body.substring(0, MAX_BODY_LENGTH - 1).stripTrailing() + "…";
        }
        return new ExplainedRule(entry.title(), body, entry.sourceCitation());
    }
}
