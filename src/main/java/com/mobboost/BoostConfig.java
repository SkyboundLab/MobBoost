package com.mobboost;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.SpawnCategory;

/** Parsed config.yml. Values are clamped so a bad edit cannot flood a server. */
public class BoostConfig {

    public double defaultMultiplier = 2.0;
    public double permissionMultiplier = 2.0;
    public int tickIntervalTicks = 20;
    public double baseAttemptsPerSecond = 12.0;
    public double spawnRadius = 96.0;
    public double minDistance = 24.0;
    public double maxDistance = 96.0;
    public boolean duplicateNaturalSpawns = true;
    public boolean duplicateSpawnerSpawns = true;
    public boolean debug = false;
    public final Map<SpawnCategory, Integer> caps = new EnumMap<>(SpawnCategory.class);
    /** UUID -> per-player entry, insertion order kept for /mobboost list. */
    public final Map<UUID, BoostManager.Entry> boostedPlayers = new LinkedHashMap<>();

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int clampInt(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static BoostConfig load(FileConfiguration cfg, Logger log) {
        BoostConfig c = new BoostConfig();
        c.defaultMultiplier = clamp(cfg.getDouble("default-multiplier", 2.0), 1.0, 10.0);
        c.permissionMultiplier = clamp(cfg.getDouble("permission-multiplier", 2.0), 1.0, 10.0);
        c.tickIntervalTicks = clampInt(cfg.getInt("tick-interval-ticks", 20), 5, 1200);
        c.baseAttemptsPerSecond = clamp(cfg.getDouble("base-attempts-per-second", 12.0), 1.0, 200.0);
        c.spawnRadius = clamp(cfg.getDouble("spawn-radius", 96.0), 16.0, 128.0);
        c.minDistance = clamp(cfg.getDouble("min-distance", 24.0), 0.0, 64.0);
        c.maxDistance = clamp(cfg.getDouble("max-distance", 96.0), c.minDistance, 128.0);
        c.duplicateNaturalSpawns = cfg.getBoolean("duplicate-natural-spawns", true);
        c.duplicateSpawnerSpawns = cfg.getBoolean("duplicate-spawner-spawns", true);
        c.debug = cfg.getBoolean("debug", false);

        c.caps.put(SpawnCategory.MONSTER, clampInt(cfg.getInt("caps.MONSTER", 70), 0, 500));
        c.caps.put(SpawnCategory.ANIMAL, clampInt(cfg.getInt("caps.ANIMAL", 10), 0, 200));
        c.caps.put(SpawnCategory.AMBIENT, clampInt(cfg.getInt("caps.AMBIENT", 15), 0, 200));
        int water = clampInt(cfg.getInt("caps.WATER", 20), 0, 200);
        c.caps.put(SpawnCategory.WATER_ANIMAL, water);
        c.caps.put(SpawnCategory.WATER_AMBIENT, water);
        c.caps.put(SpawnCategory.AXOLOTL, water);
        c.caps.put(SpawnCategory.WATER_UNDERGROUND_CREATURE, water);

        ConfigurationSection sec = cfg.getConfigurationSection("boosted-players");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(key);
                    double mult = clamp(sec.getDouble(key + ".multiplier", c.defaultMultiplier), 1.0, 10.0);
                    String name = sec.getString(key + ".name", uuid.toString());
                    c.boostedPlayers.put(uuid, new BoostManager.Entry(mult, name));
                } catch (IllegalArgumentException e) {
                    log.warning("[MobBoost] Ignoring bad boosted-players key: " + key);
                }
            }
        }
        return c;
    }

    /** Cap for a category, or -1 when the category is never spawned by us. */
    public int capFor(SpawnCategory category) {
        Integer cap = caps.get(category);
        return cap == null ? -1 : cap;
    }
}
