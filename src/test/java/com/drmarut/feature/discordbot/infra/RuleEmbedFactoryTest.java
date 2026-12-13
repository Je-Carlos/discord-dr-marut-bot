package com.drmarut.feature.discordbot.infra;

import com.drmarut.feature.ingestion.domain.ImportRunVersion;
import com.drmarut.feature.ruleexplanation.domain.ExplainedRule;
import com.drmarut.feature.rulesearch.domain.RuleEntry;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleEmbedFactoryTest {

    @Test
    void exactEmbedShowsBodyAndCitationFooter() {
        MessageEmbed embed = RuleEmbedFactory.forExact(
                new ExplainedRule("Paralyzed", "You're frozen in place.", "PF2E citation")).build();

        assertThat(embed.getTitle()).isEqualTo("Paralyzed");
        assertThat(embed.getDescription()).isEqualTo("You're frozen in place.");
        assertThat(embed.getFooter().getText()).isEqualTo("PF2E citation");
    }

    @Test
    void ambiguousEmbedListsCandidatesWithSystem() {
        MessageEmbed embed = RuleEmbedFactory.forAmbiguous(List.of(
                new RuleEntry("PF2E", "condition", "condition/prone", "Prone", "s", "c", List.of()),
                new RuleEntry("MTG", "rule", "rules/prone", "Prone", "s", "c", List.of()))).build();

        assertThat(embed.getTitle()).isEqualTo("Multiple matches");
        assertThat(embed.getDescription()).contains("Prone").contains("PF2E").contains("MTG");
    }

    @Test
    void notFoundEmbedIsHonestAndNamesQueryAndSystem() {
        MessageEmbed embed = RuleEmbedFactory.forNotFound("paralise", "PF2E").build();

        assertThat(embed.getTitle()).isEqualTo("Rule not found");
        assertThat(embed.getDescription())
                .contains("paralise")
                .contains("PF2E")
                .contains("Paralyzed");
    }

    @Test
    void helpEmbedListsImportedVersionAndPendingSystems() {
        MessageEmbed embed = RuleEmbedFactory.forHelp(List.of(
                new ImportRunVersion("PF2E", "foundryvtt/pf2e", "abc123", Instant.now()))).build();

        assertThat(embed.getDescription())
                .contains("abc123")
                .contains("MTG")
                .contains("not imported yet");
    }

    @Test
    void errorEmbedDoesNotLeakExceptionDetails() {
        MessageEmbed embed = RuleEmbedFactory.forError().build();

        assertThat(embed.getTitle()).contains("went wrong");
        assertThat(embed.getDescription()).doesNotContain("Exception");
    }
}
