package com.drmarut.feature.discordbot.infra;

import com.drmarut.feature.ingestion.domain.GameSystem;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Registers slash commands once the gateway is ready (guilds are only
 * cached by then). Never blocks startup on Discord readiness.
 */
final class SlashCommandRegistrar extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(SlashCommandRegistrar.class);

    private final DiscordBotProperties properties;
    private final AtomicBoolean registered = new AtomicBoolean(false);

    SlashCommandRegistrar(DiscordBotProperties properties) {
        this.properties = properties;
    }

    @Override
    public void onReady(ReadyEvent event) {
        if (!registered.compareAndSet(false, true)) {
            return;
        }
        JDA jda = event.getJDA();
        List<CommandData> commands = slashCommands();
        if (StringUtils.hasText(properties.guildId())) {
            Guild guild = jda.getGuildById(properties.guildId());
            if (guild == null) {
                // No silent global fallback: a configured guild means private registration.
                log.error("Configured guild {} is not accessible; slash commands not registered",
                        properties.guildId());
                return;
            }
            log.info("Registering slash commands in guild {}", properties.guildId());
            commands.forEach(c -> guild.upsertCommand(c).queue());
        } else {
            log.info("Registering slash commands globally");
            commands.forEach(c -> jda.upsertCommand(c).queue());
        }
    }

    static List<CommandData> slashCommands() {
        CommandData rule = Commands.slash("rule", "Look up a rule")
                .addOptions(new OptionData(OptionType.STRING, "query",
                        "Rule name or reference (e.g. Paralyzed)", true))
                .addOptions(new OptionData(OptionType.STRING, "system",
                                "Game system (default: all imported)", false)
                        .addChoices(
                                new Command.Choice("PF2e", GameSystem.PF2E.name()),
                                new Command.Choice("D&D 5e (2014)", GameSystem.DND5E_2014.name()),
                                new Command.Choice("D&D 5e (2024)", GameSystem.DND5E_2024.name()),
                                new Command.Choice("Magic: The Gathering", GameSystem.MTG.name())));
        CommandData help = Commands.slash("help", "Show supported systems and imported versions");
        return List.of(rule, help);
    }
}
