package com.mobboost;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * MobBoost — per-player mob spawn boosting for Paper 26.3.
 *
 * Boosted players are chosen three ways (the user asked for a mix):
 * config list, the mobboost.boosted permission, and /mobboost add|set.
 * Each boosted player has their own multiplier (1.0–10.0).
 * See SpawnBooster for how the boost actually raises spawn numbers.
 */
public class MobBoostPlugin extends JavaPlugin {

    private BoostConfig boostConfig;
    private BoostManager manager;
    private SpawnBooster booster;
    private final SpawnStats stats = new SpawnStats();
    private NamespacedKey boostedKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        boostedKey = new NamespacedKey(this, "boosted");
        loadBoostConfig();
        manager = new BoostManager(this);
        manager.loadFrom(boostConfig);
        booster = new SpawnBooster(this);
        getServer().getPluginManager().registerEvents(booster, this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(
                        new MobBoostCommand(this).buildRoot(),
                        "Manage MobBoost spawn boosts",
                        List.of("mb")));
        booster.start();
        getLogger().info("MobBoost " + getPluginMeta().getVersion() + " enabled: "
                + manager.entries().size() + " per-player entries, default "
                + boostConfig.defaultMultiplier + "x, permission "
                + boostConfig.permissionMultiplier + "x.");
    }

    @Override
    public void onDisable() {
        if (booster != null) {
            booster.stop();
        }
    }

    /** Reload config.yml and re-apply it (including the ticker interval). */
    public void reload() {
        reloadConfig();
        loadBoostConfig();
        manager.loadFrom(boostConfig);
        booster.start();
        getLogger().info("MobBoost config reloaded: " + manager.entries().size()
                + " per-player entries.");
    }

    private void loadBoostConfig() {
        boostConfig = BoostConfig.load(getConfig(), getLogger());
    }

    public BoostConfig config() {
        return boostConfig;
    }

    public BoostManager manager() {
        return manager;
    }

    public SpawnBooster booster() {
        return booster;
    }

    public SpawnStats stats() {
        return stats;
    }

    /** PDC key marking mobs this plugin spawned, so they are never duplicated. */
    public NamespacedKey boostedKey() {
        return boostedKey;
    }
}
