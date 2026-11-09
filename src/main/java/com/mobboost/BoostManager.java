package com.mobboost;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Who is boosted and by how much. Resolution order for a player:
 * 1. per-player config/command entry (highest priority),
 * 2. the mobboost.boosted permission (permission-multiplier),
 * 3. not boosted (1.0).
 */
public class BoostManager {

    public record Entry(double multiplier, String name) {}

    private final MobBoostPlugin plugin;
    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    public BoostManager(MobBoostPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadFrom(BoostConfig config) {
        entries.clear();
        entries.putAll(config.boostedPlayers);
    }

    /** Effective multiplier for a player; 1.0 means no boost. */
    public double effectiveMultiplier(Player player) {
        Entry e = entries.get(player.getUniqueId());
        if (e != null) {
            return e.multiplier();
        }
        if (player.hasPermission("mobboost.boosted")) {
            return plugin.config().permissionMultiplier;
        }
        return 1.0;
    }

    public boolean isBoosted(Player player) {
        return effectiveMultiplier(player) > 1.0;
    }

    /** Source of the player's boost, for /mobboost info. */
    public String source(Player player) {
        if (entries.containsKey(player.getUniqueId())) {
            return "config/command";
        }
        if (player.hasPermission("mobboost.boosted")) {
            return "permission mobboost.boosted";
        }
        return "none";
    }

    public Map<UUID, Entry> entries() {
        return entries;
    }

    public void set(UUID uuid, double multiplier, String name) {
        entries.put(uuid, new Entry(multiplier, name));
        persist(uuid, multiplier, name);
    }

    public boolean remove(UUID uuid) {
        if (entries.remove(uuid) == null) {
            return false;
        }
        plugin.getConfig().set("boosted-players." + uuid, null);
        plugin.saveConfig();
        return true;
    }

    private void persist(UUID uuid, double multiplier, String name) {
        plugin.getConfig().set("boosted-players." + uuid + ".multiplier", multiplier);
        plugin.getConfig().set("boosted-players." + uuid + ".name", name);
        plugin.saveConfig();
    }
}
