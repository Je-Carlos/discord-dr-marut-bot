package com.drmarut.feature.discordbot.infra;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.requests.RestAction;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SlashCommandRegistrarTest {

    @Test
    void registersCommandsInGuildWhenGuildIsResolvedAtReady() {
        JDA jda = mock(JDA.class);
        Guild guild = mock(Guild.class);
        @SuppressWarnings("unchecked")
        RestAction<Command> restAction = mock(RestAction.class);
        when(guild.upsertCommand(any(CommandData.class))).thenReturn(restAction);
        when(jda.getGuildById("123")).thenReturn(guild);
        ReadyEvent event = readyEvent(jda);

        new SlashCommandRegistrar(properties("123")).onReady(event);

        verify(guild, times(2)).upsertCommand(any(CommandData.class));
        verify(jda, never()).upsertCommand(any(CommandData.class));
    }

    @Test
    void skipsRegistrationWhenConfiguredGuildCannotBeResolved() {
        JDA jda = mock(JDA.class);
        when(jda.getGuildById("missing")).thenReturn(null);

        new SlashCommandRegistrar(properties("missing")).onReady(readyEvent(jda));

        verify(jda, never()).upsertCommand(any(CommandData.class));
    }

    @Test
    void registersCommandsGloballyWhenNoGuildConfigured() {
        JDA jda = mock(JDA.class);
        @SuppressWarnings("unchecked")
        RestAction<Command> restAction = mock(RestAction.class);
        when(jda.upsertCommand(any(CommandData.class))).thenReturn(restAction);

        new SlashCommandRegistrar(properties("")).onReady(readyEvent(jda));

        verify(jda, times(2)).upsertCommand(any(CommandData.class));
    }

    private static ReadyEvent readyEvent(JDA jda) {
        ReadyEvent event = mock(ReadyEvent.class);
        when(event.getJDA()).thenReturn(jda);
        return event;
    }

    private static DiscordBotProperties properties(String guildId) {
        return new DiscordBotProperties(true, "token", guildId);
    }
}
