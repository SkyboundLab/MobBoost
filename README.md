# MobBoost

Boosts mob spawns around chosen players. You set a multiplier from 1x to 10x for each player. Paper 26.3.

Vanilla stops spawning at a per-chunk mob cap. MobBoost copies natural and spawner spawns near a boosted player, so a 3x player gets two extra copies of each spawn. It also runs extra spawn attempts every second: 12 at 2x and 24 at 3x. Those attempts follow vanilla rules: at least 24 blocks from any player, dark for hostiles, solid floor. The cap for each player is the vanilla cap times the multiplier.

## Boost a player

Add the player to `boosted-players` in `plugins/MobBoost/config.yml` with a multiplier, or run `/mobboost add <player> 3`. The `mobboost.boosted` permission gives `permission-multiplier`, 2x by default. A per-player entry overrides it.

## Commands

`/mobboost`, or `/mb`. The first three need `mobboost.admin`.

| Command | What it does |
|---|---|
| `add <player> [multiplier]` | Boost a player |
| `set <player> <multiplier>` | Change a player's multiplier |
| `remove <player>` | Remove a player's entry |
| `list` | List the per-player entries |
| `info [player]` | Show the effective multiplier and its source |
| `count [player]` | Count living mobs by category near the player |
| `reload` | Reload `config.yml` |
| `debug` | Show version, config, counters and boosted players |
