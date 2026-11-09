package com.mobboost;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

/**
 * The two mechanisms that actually raise spawn numbers around a boosted
 * player. Vanilla spawning is per-chunk with a mob cap, so neither a cap
 * raise nor extra attempts alone would do it:
 *
 * 1. Duplication — when vanilla (NATURAL) or a spawner (SPAWNER) spawns a
 *    mob near a boosted player, spawn extra copies of exactly that mob.
 *    Expected extra copies = multiplier - 1, so a 2x player gets exactly
 *    one extra copy per natural spawn, a 3x player two.
 * 2. Supplemental attempts — every tick-interval, run (multiplier - 1) x
 *    base-attempts extra spawn attempts around each boosted player, using
 *    vanilla position rules (>=24 blocks from any player, dark for
 *    hostiles, solid floor, loaded chunk). These bypass the vanilla cap
 *    (Bukkit spawnEntity does not check it) but respect a per-player local
 *    cap of vanilla-cap x multiplier, so numbers stay bounded and the
 *    boost is measurable instead of a runaway flood.
 *
 * Every per-player update is wrapped in its own try/catch: one throwing
 * player must never silently cancel the repeating task.
 */
public class SpawnBooster implements Listener {

    private static final double MIN_PLAYER_DISTANCE_SQ = 24.0 * 24.0;

    private final MobBoostPlugin plugin;
    private final Random random = new Random();
    private BukkitTask task;
    private long lastDebugMinute = 0;

    public SpawnBooster(MobBoostPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(
                plugin, this::tick, 20L, plugin.config().tickIntervalTicks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    // ---- ticker -------------------------------------------------------

    private void tick() {
        SpawnStats stats = plugin.stats();
        stats.ticks++;
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                tickPlayer(player);
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING,
                        "[MobBoost] Spawn tick failed for " + player.getName(), e);
            }
        }
        BoostConfig cfg = plugin.config();
        if (cfg.debug && stats.ticks - lastDebugMinute >= 1200) {
            lastDebugMinute = stats.ticks;
            plugin.getLogger().info(String.format(
                    "[MobBoost] ticks=%d attempts=%d supplemental=%d naturalSeen=%d duplicates=%d suppressedByCap=%d failedLocation=%d",
                    stats.ticks, stats.attempts, stats.supplementalSpawned, stats.naturalSeen,
                    stats.duplicatesSpawned, stats.suppressedByCap, stats.failedLocation));
        }
    }

    private void tickPlayer(Player player) {
        double mult = plugin.manager().effectiveMultiplier(player);
        if (mult <= 1.0) {
            return;
        }
        BoostConfig cfg = plugin.config();
        SpawnStats stats = plugin.stats();
        double seconds = cfg.tickIntervalTicks / 20.0;
        int attempts = (int) Math.round((mult - 1.0) * cfg.baseAttemptsPerSecond * seconds);
        if (attempts <= 0) {
            return;
        }
        Map<SpawnCategory, Integer> counts = countNearby(player);
        World world = player.getWorld();
        boolean night = world.getTime() >= 13000 && world.getTime() <= 23000;
        for (int i = 0; i < attempts; i++) {
            stats.attempts++;
            SpawnCategory category = pickCategory(night);
            int cap = cfg.capFor(category);
            if (cap < 0) {
                continue;
            }
            if (counts.getOrDefault(category, 0) >= Math.round(cap * mult)) {
                stats.suppressedByCap++;
                continue;
            }
            MobPicker.Kind kind = pickKind(category, night);
            EntityType type = MobPicker.pick(world, category, kind, random);
            if (type == null) {
                continue;
            }
            Location loc = findLocation(player, kind, category);
            if (loc == null) {
                stats.failedLocation++;
                continue;
            }
            Entity spawned = world.spawnEntity(loc, type, CreatureSpawnEvent.SpawnReason.CUSTOM);
            tagBoosted(spawned);
            if (spawned instanceof LivingEntity living) {
                living.setRemoveWhenFarAway(true);
            }
            counts.merge(category, 1, Integer::sum);
            stats.supplementalSpawned++;
        }
    }

    /** Time-aware category weights: monsters dominate at night, creatures by day. */
    private SpawnCategory pickCategory(boolean night) {
        int roll = random.nextInt(100);
        if (night) {
            if (roll < 78) return SpawnCategory.MONSTER;
            if (roll < 86) return SpawnCategory.AMBIENT;
            if (roll < 94) return SpawnCategory.WATER_ANIMAL;
            return SpawnCategory.WATER_AMBIENT;
        }
        if (roll < 42) return SpawnCategory.MONSTER;
        if (roll < 76) return SpawnCategory.ANIMAL;
        if (roll < 84) return SpawnCategory.AMBIENT;
        if (roll < 94) return SpawnCategory.WATER_ANIMAL;
        return SpawnCategory.WATER_AMBIENT;
    }

    private MobPicker.Kind pickKind(SpawnCategory category, boolean night) {
        switch (category) {
            case WATER_ANIMAL:
            case WATER_AMBIENT:
                return MobPicker.Kind.WATER;
            case AMBIENT:
                return MobPicker.Kind.CAVE;
            case ANIMAL:
                return MobPicker.Kind.SURFACE;
            default: // MONSTER
                if (!night && random.nextInt(100) < 55) {
                    return MobPicker.Kind.CAVE; // day surface is lit; caves still spawn
                }
                return random.nextInt(100) < 70 ? MobPicker.Kind.SURFACE : MobPicker.Kind.CAVE;
        }
    }

    // ---- duplication --------------------------------------------------

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        try {
            duplicate(event);
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "[MobBoost] Duplication failed", e);
        }
    }

    private void duplicate(CreatureSpawnEvent event) {
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        BoostConfig cfg = plugin.config();
        if (reason == CreatureSpawnEvent.SpawnReason.NATURAL) {
            if (!cfg.duplicateNaturalSpawns) {
                return;
            }
        } else if (reason == CreatureSpawnEvent.SpawnReason.SPAWNER) {
            if (!cfg.duplicateSpawnerSpawns) {
                return;
            }
        } else {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof LivingEntity)) {
            return;
        }
        if (isBoostedSpawn(entity)) {
            return; // our own supplemental/duplicated mob, never re-duplicate
        }
        SpawnCategory category = entity.getSpawnCategory();
        if (category == SpawnCategory.MISC || cfg.capFor(category) < 0) {
            return;
        }
        // Nearest boosted player within radius; highest multiplier wins
        // when several boosted players are near the same spawn.
        Location spawnLoc = event.getLocation();
        Player best = null;
        double bestMult = 1.0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.getWorld().equals(spawnLoc.getWorld())) {
                continue;
            }
            if (p.getLocation().distanceSquared(spawnLoc) > cfg.spawnRadius * cfg.spawnRadius) {
                continue;
            }
            double m = plugin.manager().effectiveMultiplier(p);
            if (m > bestMult) {
                bestMult = m;
                best = p;
            }
        }
        if (best == null) {
            return;
        }
        plugin.stats().naturalSeen++;
        Map<SpawnCategory, Integer> counts = countNearby(best);
        if (counts.getOrDefault(category, 0) >= Math.round(cfg.capFor(category) * bestMult)) {
            plugin.stats().suppressedByCap++;
            return;
        }
        double extra = bestMult - 1.0;
        int copies = (int) Math.floor(extra);
        if (random.nextDouble() < extra - copies) {
            copies++;
        }
        boolean requireDark = reason == CreatureSpawnEvent.SpawnReason.NATURAL
                && (category == SpawnCategory.MONSTER || category == SpawnCategory.AMBIENT);
        for (int i = 0; i < copies; i++) {
            Location loc = findDuplicateSpot(spawnLoc, category, requireDark);
            if (loc == null) {
                continue;
            }
            Entity copy = spawnLoc.getWorld().spawnEntity(
                    loc, entity.getType(), CreatureSpawnEvent.SpawnReason.CUSTOM);
            tagBoosted(copy);
            if (copy instanceof LivingEntity living) {
                living.setRemoveWhenFarAway(true);
            }
            plugin.stats().duplicatesSpawned++;
        }
    }

    // ---- counting -----------------------------------------------------

    /** Living mobs per category within spawn-radius of the player. */
    public Map<SpawnCategory, Integer> countNearby(Player player) {
        Map<SpawnCategory, Integer> counts = new EnumMap<>(SpawnCategory.class);
        double r = plugin.config().spawnRadius;
        for (Entity e : player.getWorld().getNearbyEntities(
                player.getLocation(), r, r, r, e -> e instanceof LivingEntity)) {
            counts.merge(e.getSpawnCategory(), 1, Integer::sum);
        }
        return counts;
    }

    // ---- position rules (vanilla-like) --------------------------------

    private Location findLocation(Player player, MobPicker.Kind kind, SpawnCategory category) {
        World world = player.getWorld();
        for (int attempt = 0; attempt < 3; attempt++) {
            Location spot = randomSpotNear(player);
            if (spot == null) {
                continue;
            }
            Location loc = null;
            switch (kind) {
                case SURFACE:
                    loc = surfaceSpot(world, spot);
                    if (loc != null && !validLandSpot(world, loc, category, true)) {
                        loc = null;
                    }
                    break;
                case CAVE:
                    loc = caveSpot(world, spot, player);
                    if (loc != null && !validLandSpot(world, loc, category, true)) {
                        loc = null;
                    }
                    break;
                case WATER:
                    loc = waterSpot(world, spot);
                    break;
            }
            if (loc != null) {
                return loc;
            }
        }
        return null;
    }

    /** Random x/z between min-distance and max-distance of the player. */
    private Location randomSpotNear(Player player) {
        BoostConfig cfg = plugin.config();
        double angle = random.nextDouble() * 2 * Math.PI;
        double dist = cfg.minDistance + random.nextDouble() * (cfg.maxDistance - cfg.minDistance);
        int x = player.getLocation().getBlockX() + (int) Math.round(Math.cos(angle) * dist);
        int z = player.getLocation().getBlockZ() + (int) Math.round(Math.sin(angle) * dist);
        World world = player.getWorld();
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return null;
        }
        Location loc = new Location(world, x + 0.5, 0, z + 0.5);
        if (!world.getWorldBorder().isInside(loc)) {
            return null;
        }
        return loc;
    }

    private Location surfaceSpot(World world, Location spot) {
        int x = spot.getBlockX();
        int z = spot.getBlockZ();
        int y = world.getHighestBlockYAt(x, z);
        if (y <= world.getMinHeight() || y + 2 > world.getMaxHeight()) {
            return null;
        }
        return new Location(world, x + 0.5, y + 1, z + 0.5);
    }

    private Location caveSpot(World world, Location spot, Player player) {
        int low = Math.max(world.getMinHeight(), player.getLocation().getBlockY() - 24);
        int high = Math.min(world.getMaxHeight() - 2, player.getLocation().getBlockY() + 8);
        if (high <= low) {
            return null;
        }
        int y = low + random.nextInt(high - low);
        return new Location(world, spot.getBlockX() + 0.5, y, spot.getBlockZ() + 0.5);
    }

    private Location waterSpot(World world, Location spot) {
        int x = spot.getBlockX();
        int z = spot.getBlockZ();
        int top = world.getHighestBlockYAt(x, z);
        // Surface water first, then a random submerged depth.
        for (int i = 0; i < 3; i++) {
            int y = i == 0 ? top : top - random.nextInt(6) - 1;
            if (y <= world.getMinHeight() || y + 1 > world.getMaxHeight()) {
                continue;
            }
            Block feet = world.getBlockAt(x, y, z);
            Block head = world.getBlockAt(x, y + 1, z);
            if (feet.getType() == Material.WATER && head.getType() == Material.WATER
                    && farFromAllPlayers(feet.getLocation())) {
                return new Location(world, x + 0.5, y, z + 0.5);
            }
        }
        return null;
    }

    /** Feet + head air, solid floor, >=24 from every player, right light. */
    private boolean validLandSpot(World world, Location loc, SpawnCategory category, boolean checkLight) {
        Block feet = loc.getBlock();
        Block head = world.getBlockAt(loc.getBlockX(), loc.getBlockY() + 1, loc.getBlockZ());
        Block floor = world.getBlockAt(loc.getBlockX(), loc.getBlockY() - 1, loc.getBlockZ());
        if (!isAir(feet.getType()) || !isAir(head.getType())) {
            return false;
        }
        if (!floor.getType().isSolid() || floor.getType().name().endsWith("_LEAVES")) {
            return false;
        }
        if (!farFromAllPlayers(loc)) {
            return false;
        }
        if (!checkLight) {
            return true;
        }
        if (category == SpawnCategory.MONSTER || category == SpawnCategory.AMBIENT) {
            return feet.getLightFromBlocks() == 0; // block light only: moonlight is fine
        }
        if (category == SpawnCategory.ANIMAL) {
            return feet.getLightLevel() >= 9 && floor.getType() == Material.GRASS_BLOCK;
        }
        return true;
    }

    private boolean farFromAllPlayers(Location loc) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.getWorld().equals(loc.getWorld())) {
                continue;
            }
            if (p.getLocation().distanceSquared(loc) < MIN_PLAYER_DISTANCE_SQ) {
                return false;
            }
        }
        return true;
    }

    private Location findDuplicateSpot(Location origin, SpawnCategory category, boolean requireDark) {
        World world = origin.getWorld();
        for (int i = 0; i < 6; i++) {
            int dx = random.nextInt(9) - 4;
            int dz = random.nextInt(9) - 4;
            int dy = random.nextInt(3) - 1;
            Location loc = new Location(world,
                    origin.getBlockX() + dx + 0.5,
                    origin.getBlockY() + dy,
                    origin.getBlockZ() + dz + 0.5);
            if (loc.getBlockY() < world.getMinHeight() || loc.getBlockY() + 1 > world.getMaxHeight()) {
                continue;
            }
            Block feet = loc.getBlock();
            Block head = world.getBlockAt(loc.getBlockX(), loc.getBlockY() + 1, loc.getBlockZ());
            Block floor = world.getBlockAt(loc.getBlockX(), loc.getBlockY() - 1, loc.getBlockZ());
            if (!isAir(feet.getType()) || !isAir(head.getType()) || !floor.getType().isSolid()) {
                continue;
            }
            if (!farFromAllPlayers(loc)) {
                continue;
            }
            if (requireDark && feet.getLightFromBlocks() != 0) {
                continue;
            }
            return loc;
        }
        // Fall back to the exact vanilla spot, which is known valid.
        return origin.clone();
    }

    private static boolean isAir(Material type) {
        return type == Material.AIR || type == Material.CAVE_AIR || type == Material.VOID_AIR;
    }

    // ---- tagging ------------------------------------------------------

    private void tagBoosted(Entity entity) {
        entity.getPersistentDataContainer().set(
                plugin.boostedKey(), PersistentDataType.BYTE, (byte) 1);
    }

    private boolean isBoostedSpawn(Entity entity) {
        return entity.getPersistentDataContainer().has(plugin.boostedKey(), PersistentDataType.BYTE);
    }
}
