# MobBoost

MobBoost raises mob spawn rates around chosen players. You set a multiplier from 1x to 10x per player. Built for Paper 26.3.

## How it works

Vanilla spawns mobs per chunk and stops at a mob cap. Raising the cap alone changes nothing while spawn attempts are the bottleneck, and extra attempts alone change nothing once the cap is full. MobBoost does both near a boosted player.

It copies natural spawns and spawner spawns. The number of copies is the multiplier minus 1, so the extra mobs are the kinds vanilla would have spawned in that chunk.

It also runs extra spawn attempts every second. A 2x player gets 12 extra attempts per second and a 3x player gets 24. The attempts follow vanilla position rules: at least 24 blocks from any player, dark for hostiles, solid floor.

A per-player cap keeps the numbers bounded. The cap is the vanilla cap times the multiplier: MONSTER 70, ANIMAL 10, AMBIENT 15, WATER 20.

## Boost a player

Add a per-player entry to `boosted-players` in `plugins/MobBoost/config.yml`, or run `/mobboost add <player> 3` as an admin. A per-player entry wins over everything else.

A player with the `mobboost.boosted` permission and no entry gets `permission-multiplier`, which defaults to 2x.

## Commands

`/mobboost`, or `/mb`:

| Command | What it does |
|---|---|
| `add <player> [multiplier]` | Boost a player (admin) |
| `set <player> <multiplier>` | Change a player's multiplier (admin) |
| `remove <player>` | Remove a player's entry (admin) |
| `list` | Show the per-player entries |
| `info [player]` | Show the effective multiplier and where it comes from |
| `count [player]` | Count living mobs by category within `spawn-radius` blocks |
| `reload` | Reload `config.yml` |
| `debug` | Show version, config, counters and boosted players |

## Install

Stop the server, put `MobBoost-1.0.0.jar` in `plugins/`, and start it. A new jar needs a restart, so do not use `/reload`. Then run `/mobboost add <player> 3`, or edit the config list and run `/mobboost reload`.

## Config

`plugins/MobBoost/config.yml` holds `default-multiplier`, `permission-multiplier`, `tick-interval-ticks`, `base-attempts-per-second`, `spawn-radius`, `min-distance`, `max-distance`, `duplicate-natural-spawns`, `duplicate-spawner-spawns`, `caps`, `debug` and `boosted-players`.

## Build

Run `mvn package`. It builds against Paper 26.3 with Java 25. `mvn -Ptest1218 package` builds the same source against Paper 1.21.8.
