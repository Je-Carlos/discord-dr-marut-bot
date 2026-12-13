# FEAT-040 Discord Rule Command Spec

## Objective

Define the first Discord interaction that exposes rules lookup to end users.

## Initial Focus

- Slash command `/rule`
- Discord adapter boundaries
- Low-confidence and ambiguity UX
- Minimal help/about behavior

## Implementation status

- `/rule` (query + optional system) and `/help` are registered globally or per-guild when `DRMARUT_DISCORD_GUILD_ID` is set.
- Ambiguity renders as a plain list; component buttons/interactions are deferred.
