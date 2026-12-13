package com.drmarut.feature.discordbot.infra;

import com.drmarut.feature.ingestion.application.RuleIngestionService;
import com.drmarut.feature.ruleexplanation.application.RuleExplanationService;
import com.drmarut.feature.rulesearch.application.RuleSearchService;
import com.drmarut.feature.rulesearch.domain.SearchResult;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** JDA adapter only: delegates lookup to application services and renders embeds. */
@Component
public class RuleSlashCommandListener extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(RuleSlashCommandListener.class);

    private final RuleSearchService searchService;
    private final RuleExplanationService explanationService;
    private final RuleIngestionService ingestionService;

    public RuleSlashCommandListener(RuleSearchService searchService,
                                    RuleExplanationService explanationService,
                                    RuleIngestionService ingestionService) {
        this.searchService = searchService;
        this.explanationService = explanationService;
        this.ingestionService = ingestionService;
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        try {
            switch (event.getName()) {
                case "rule" -> handleRule(event);
                case "help" -> event.replyEmbeds(
                        RuleEmbedFactory.forHelp(ingestionService.latestSuccessfulRuns()).build()).queue();
                default -> {
                    // Unknown command: nothing to do.
                }
            }
        } catch (RuntimeException e) {
            log.error("Slash command '{}' failed", event.getName(), e);
            event.replyEmbeds(RuleEmbedFactory.forError().build()).queue();
        }
    }

    private void handleRule(SlashCommandInteractionEvent event) {
        String query = optionValue(event, "query");
        String gameSystem = optionValue(event, "system");
        SearchResult result = searchService.search(query, gameSystem.isBlank() ? null : gameSystem);
        EmbedBuilder embed = switch (result) {
            case SearchResult.ExactMatch exact ->
                    RuleEmbedFactory.forExact(explanationService.explain(exact.entry()));
            case SearchResult.Ambiguous ambiguous ->
                    RuleEmbedFactory.forAmbiguous(ambiguous.candidates());
            case SearchResult.NotFound notFound ->
                    RuleEmbedFactory.forNotFound(query, gameSystem.isBlank() ? null : gameSystem);
        };
        event.replyEmbeds(embed.build()).queue();
    }

    private static String optionValue(SlashCommandInteractionEvent event, String name) {
        OptionMapping option = event.getOption(name);
        return option == null ? "" : option.getAsString();
    }
}
