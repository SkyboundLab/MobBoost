# MobBoost

Boosts mob spawns around chosen players, 1x to 10x per player. Paper 26.3.

Vanilla spawns stop at a per-chunk mob cap. MobBoost copies natural and spawner spawns near a boosted player, adding multiplier minus 1 extra copies of each. It also runs extra spawn attempts every second: 12 at 2x and 24 at 3x. The attempts follow vanilla rules: at least 24 blocks from any player, dark for hostiles, solid floor. A per-player cap of vanilla cap times multiplier keeps the numbers bounded.

## Boost a player

Add the player to `boosted-players` in `plugins/MobBoost/config.yml` with a multiplier, or run `/mobboost add <player> 3`. The `mobboost.boosted` permission gives `permission-multiplier`, 2x by default. A per-player entry wins.

## Commands

`/mobboost`, or `/mb`. The first three need `mobboost.admin`.

| Command | What it does |
|---|---|
| `add <player> [multiplier]` | Boost a player |
| `set <player> <multiplier>` | Change a player's multiplier |
| `remove <player>` | Remove a player's entry |
| `list` | Per-player entries |
| `info [player]` | Effective multiplier and its source |
| `count [player]` | Living mobs by category near the player |
| `reload` | Reload `config.yml` |
| `debug` | Version, config, counters, boosted players |

Settings live in `plugins/MobBoost/config.yml`: multiplier defaults, tick interval, spawn radius, caps and the boosted list.
