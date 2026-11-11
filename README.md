# MobBoost

Boosts mob spawn rates around chosen players by a per-player multiplier (1x-10x). Paper 26.3.

Vanilla spawning is chunk-based with a mob cap, so MobBoost does two things: it duplicates natural and spawner spawns near a boosted player (extra copies = multiplier minus 1), and it runs extra spawn attempts every second ((multiplier minus 1) x 12) using vanilla position rules (at least 24 blocks from any player, dark for hostiles, solid floor). Both respect a per-player cap of vanilla cap x multiplier (MONSTER 70, ANIMAL 10, AMBIENT 15, water 20), so numbers stay bounded.

## Boosting players

Three ways, in priority order:

1. `boosted-players:` in `plugins/MobBoost/config.yml` (UUID to multiplier)
2. the `mobboost.boosted` permission (gives `permission-multiplier`, default 2x)
3. `/mobboost add|set|remove <player> [multiplier]` (admin)

## Commands

`/mobboost` (alias `/mb`):

- `add <player> [multiplier]` / `set <player> <multiplier>` / `remove <player>` (admin, `mobboost.admin`)
- `list`: per-player entries
- `info [player]`: effective multiplier and its source
- `count [player]`: living mobs by category within 96 blocks
- `reload`: reload config.yml
- `debug`: version, config, counters, boosted players

## Install

Stop the server, drop `MobBoost-1.0.0.jar` in `plugins/`, start it (never `/reload` to load a new jar). Then `/mobboost add <player> 3`, or edit the config list and `/mobboost reload`.

## Config

`plugins/MobBoost/config.yml`: `default-multiplier`, `permission-multiplier`, `tick-interval-ticks`, `base-attempts-per-second`, `spawn-radius`, `min-distance`, `max-distance`, `duplicate-natural-spawns`, `duplicate-spawner-spawns`, `caps`, `debug`, `boosted-players`.

## Build

`mvn package` (Paper 26.3, Java 25). `mvn -Ptest1218 package` builds the same source against Paper 1.21.8.
