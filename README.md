# MobBoost

Increases mob spawn rates around selected players. Each player can have a multiplier from **1x to 10x**. Supports Paper 26.3.

## How it works

Minecraft limits natural mob spawns using a per-chunk mob cap. MobBoost increases spawns in two ways:

- **Extra spawns:** Copies natural and spawner-generated mobs near boosted players. For example, a 3x multiplier creates two additional copies of each spawn.
- **Extra spawn attempts:** Runs additional spawn attempts every second. For example, 2x adds 12 attempts and 3x adds 24.

Extra spawn attempts follow vanilla spawning rules, including player distance, light levels, and valid ground.

Each boosted player also gets a mob cap equal to the vanilla cap multiplied by their boost.

## Boosting players

There are two ways to boost a player:

- **Command:** `/mobboost add <player> 3`
- **Config:** Add the player and multiplier to `boosted-players` in `plugins/MobBoost/config.yml`.

Players with the `mobboost.boosted` permission automatically receive the configured `permission-multiplier` (2x by default).

A per-player config entry overrides the permission multiplier.

## Commands

Use `/mobboost` or `/mb` to access the plugin.

The first three commands require `mobboost.admin`.

| Command | Description |
|---|---|
| `/mb add <player> [multiplier]` | Add a player with an optional multiplier. |
| `/mb set <player> <multiplier>` | Change a player's multiplier. |
| `/mb remove <player>` | Remove a player's boost entry. |
| `/mb list` | List all configured player boosts. |
| `/mb info [player]` | Show the effective multiplier and its source. |
| `/mb count [player]` | Count nearby living mobs by category. |
| `/mb reload` | Reload the configuration. |
| `/mb debug` | Display the plugin version, configuration, counters, and boosted players. |
