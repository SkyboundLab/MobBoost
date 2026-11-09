# MobBoost 1.0.0 — per-player mob spawn boosting (Paper 26.3)

Boosts mob spawn rates around chosen players by a factor each player sets
(1x–10x). Built against Paper API `26.3.build.244-stable` (Java 25,
`api-version: 26.3`); the same source also builds against Paper 1.21.8
(`mvn -Ptest1218 package`) for bot testing.

## Why it actually increases spawns

Vanilla spawning is per-chunk with a mob cap, so neither a cap raise nor
extra attempts alone would do it. MobBoost does both:

1. **Duplication** — when vanilla (`NATURAL`) or a spawner (`SPAWNER`)
   spawns a mob near a boosted player, extra copies of exactly that mob
   spawn nearby. Expected extra copies = multiplier − 1, so 2x adds one
   copy per natural spawn and 3x adds two. This is what guarantees the
   extra mobs are exactly the kinds vanilla would spawn there.
2. **Supplemental attempts** — every second, `(multiplier − 1) × 12`
   extra spawn attempts run around each boosted player (24/s at 3x),
   using vanilla position rules (≥24 blocks from any player, dark for
   hostiles, solid floor, loaded chunk, inside the world border).
   These bypass the vanilla cap but respect a per-player local cap of
   vanilla-cap × multiplier (MONSTER 70, ANIMAL 10, AMBIENT 15, water 20),
   so numbers stay bounded and the boost is measurable, not a flood.
   Supplemental mobs despawn like natural mobs. The supplemental picker
   uses curated biome/dimension tables; duplication covers exact types.

## Picking boosted players (all three, mixed)

- **Config list** — `boosted-players:` in `plugins/MobBoost/config.yml`,
  UUID → multiplier (+ name for readability).
- **Permission** — `mobboost.boosted` gives `permission-multiplier`
  (default 2x) to anyone who has it.
- **Command** — `/mobboost add|set|remove <player> [multiplier]`
  (admin, `mobboost.admin`). Resolution order: per-player entry, then
  permission, then not boosted. `/mobboost add` refuses a name that never
  joined (no Mojang lookup, so no wrong UUIDs stored).

## Commands (`/mobboost`, alias `/mb`)

- `add <player> [multiplier]` / `set <player> <multiplier>` / `remove <player>`
- `list` — all per-player entries
- `info [player]` — effective factor + source (config/command, permission, none)
- `count [player]` — living mobs by category within 96 blocks
- `reload` — reload config.yml (ticker interval re-applies)
- `debug` — version, config, counters, boosted players + nearby counts

## Config (`plugins/MobBoost/config.yml`)

`default-multiplier: 2.0`, `permission-multiplier: 2.0`,
`tick-interval-ticks: 20`, `base-attempts-per-second: 12`,
`spawn-radius: 96`, `min-distance: 24`, `max-distance: 96`,
`duplicate-natural-spawns: true`, `duplicate-spawner-spawns: true`,
`caps: {MONSTER: 70, ANIMAL: 10, AMBIENT: 15, WATER: 20}`,
`debug: false` (logs a one-line stats summary every minute).

## Install (stop, swap, start — /reload never loads a new jar)

1. Stop the server.
2. Put `MobBoost-1.0.0.jar` in `plugins/`.
3. Start the server. `plugins/MobBoost/config.yml` is created on first run.
4. `/mobboost add <player> 3` (or edit the config list and `/mobboost reload`).

## Verified live

- **Paper 26.3-244**: enables clean, `/mobboost list|debug` work from
  console, `/mobboost add` rejects a never-joined player with a clear
  message. Zero plugin errors (the only ERROR lines are Paper's version
  fetcher failing through the sandbox proxy).
- **Paper 1.21.8-60 + mineflayer bot** (same source, 1.21.8 build;
  mineflayer tops out at 26.1, so no 26.3 bot exists): one bot, plains,
  night, hard, 180 s per phase, counts by the plugin's own
  `/mobboost count` (radius 96), mobs cleared between phases.
  - Unboosted equilibrium: **~115 mobs** (MONSTER ~61).
  - Boosted 3x equilibrium: **~300 mobs** (MONSTER 210 = 70 × 3 cap).
  - Boosted-phase counters: 4,392 attempts, 393 supplemental spawns,
    168 natural spawns seen → 268 duplicates.
  - A second bot run confirmed the client itself sees ~80–90 mobs
    within 48 blocks while boosted (zombies, skeletons, spiders,
    creepers, endermen, witches, slimes, drowned, bats, fish).

## Still needs a real-player check on your 26.3 server

Join with a boosted player at night and compare `/mobboost count` around
them vs an unboosted player. The 26.3 jar is load-verified only; the
spawn numbers above were measured on 1.21.8 because no 26.3 bot exists.
