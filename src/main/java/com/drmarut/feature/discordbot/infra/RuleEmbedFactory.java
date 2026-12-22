package com.drmarut.feature.discordbot.infra;

import com.drmarut.feature.ingestion.domain.GameSystem;
import com.drmarut.feature.ingestion.domain.ImportRunVersion;
import com.drmarut.feature.ruleexplanation.domain.ExplainedRule;
import com.drmarut.feature.rulesearch.domain.RuleEntry;
import net.dv8tion.jda.api.EmbedBuilder;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Pure mapping from search/explanation outcomes to Discord embeds. */
final class RuleEmbedFactory {

    private RuleEmbedFactory() {
    }

    static EmbedBuilder forExact(ExplainedRule explained) {
        return new EmbedBuilder()
                .setTitle(truncate(explained.title(), 256))
                .setDescription(explained.body().isBlank() ? "No summary available." : explained.body())
                .setFooter(truncate(explained.citation(), 2048));
    }

    static EmbedBuilder forAmbiguous(List<RuleEntry> candidates) {
        StringBuilder description = new StringBuilder("Which one did you mean?\n");
        for (RuleEntry candidate : candidates) {
            description.append("- **").append(candidate.title()).append("** (")
                    .append(candidate.gameSystem()).append(")\n");
        }
        return new EmbedBuilder()
                .setTitle("Multiple matches")
                .setDescription(description.toString().strip())
                .setFooter("Refine your query or use the system parameter.");
    }

    static EmbedBuilder forNotFound(String rawQuery, String gameSystem) {
        String where = gameSystem == null ? "" : " in " + gameSystem;
        return new EmbedBuilder()
                .setTitle("Rule not found")
                .setDescription("I could not find a rule matching **" + rawQuery + "**" + where + ". "
                        + "Matching ignores case and accents, but not wording — "
                        + "PF2e condition names are in English, e.g. `Paralyzed`.")
                .setFooter("No match means no answer: nothing was invented.");
    }

    static EmbedBuilder forError() {
        return new EmbedBuilder()
                .setTitle("Something went wrong")
                .setDescription("The lookup failed unexpectedly. Please try again later.");
    }

    static EmbedBuilder forHelp(List<ImportRunVersion> latestVersions) {
        Map<String, ImportRunVersion> bySystem = latestVersions.stream()
                .collect(Collectors.toMap(ImportRunVersion::gameSystem, v -> v, (a, b) -> a));
        StringBuilder description = new StringBuilder("Use `/rule query:<name> system:<system>` to look up a rule.\n\n");
        for (GameSystem system : GameSystem.values()) {
            ImportRunVersion version = bySystem.get(system.name());
            description.append("• ").append(system.name()).append(": ");
            if (version == null) {
                description.append("not imported yet\n");
            } else {
                description.append(version.sourceName())
                        .append(" @").append(version.sourceVersion()).append("\n");
            }
        }
        return new EmbedBuilder()
                .setTitle("Dr Marut — help")
                .setDescription(description.toString().strip());
    }

    private static String truncate(String value, int max) {
        return value == null ? "" : value.length() > max ? value.substring(0, max) : value;
    }
}
