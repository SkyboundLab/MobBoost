package com.mobboost;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.entity.Player;

/**
 * Brigadier command tree. Paper plugins cannot use plugin.yml commands or
 * JavaPlugin#getCommand, so everything is registered through the Paper
 * Brigadier registrar (see MobBoostPlugin).
 *
 * /mobboost add <player> [multiplier]    - boost a player (admin)
 * /mobboost remove <player>              - stop boosting a player (admin)
 * /mobboost set <player> <multiplier>    - change a player's factor (admin)
 * /mobboost list                         - all per-player entries (admin)
 * /mobboost info [player]                - effective factor + source
 * /mobboost count [player]               - mobs by category around a player
 * /mobboost reload                       - reload config.yml (admin)
 * /mobboost debug                        - live state + counters (admin)
 */
public class MobBoostCommand {

    private final MobBoostPlugin plugin;

    public MobBoostCommand(MobBoostPlugin plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> buildRoot() {
        return Commands.literal("mobboost")
                .executes(this::infoSelf)
                .then(Commands.literal("add")
                        .requires(s -> s.getSender().hasPermission("mobboost.admin"))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(ctx -> add(ctx, plugin.config().defaultMultiplier))
                                .then(Commands.argument("multiplier",
                                                DoubleArgumentType.doubleArg(1.0, 10.0))
                                        .executes(ctx -> add(ctx,
                                                ctx.getArgument("multiplier", Double.class))))))
                .then(Commands.literal("remove")
                        .requires(s -> s.getSender().hasPermission("mobboost.admin"))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(this::remove)))
                .then(Commands.literal("set")
                        .requires(s -> s.getSender().hasPermission("mobboost.admin"))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .then(Commands.argument("multiplier",
                                                DoubleArgumentType.doubleArg(1.0, 10.0))
                                        .executes(ctx -> set(ctx,
                                                ctx.getArgument("multiplier", Double.class))))))
                .then(Commands.literal("list")
                        .requires(s -> s.getSender().hasPermission("mobboost.admin"))
                        .executes(this::list))
                .then(Commands.literal("info")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(this::infoOther))
                        .executes(this::infoSelf))
                .then(Commands.literal("count")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .requires(s -> s.getSender().hasPermission("mobboost.admin"))
                                .executes(this::countOther))
                        .executes(this::countSelf))
                .then(Commands.literal("reload")
                        .requires(s -> s.getSender().hasPermission("mobboost.admin"))
                        .executes(this::reload))
                .then(Commands.literal("debug")
                        .requires(s -> s.getSender().hasPermission("mobboost.admin"))
                        .executes(this::debug))
                .build();
    }

    // ---- helpers ------------------------------------------------------

    private void send(CommandSender sender, String text) {
        sender.sendMessage(Component.text(text));
    }

    private void send(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }

    /** Resolve a name (or UUID) to an offline player: online first, then the
     * server's known-player list. A name that never joined cannot be resolved
     * to a UUID without a Mojang lookup, so it is rejected with a clear
     * message instead of storing a wrong (offline-mode) UUID. */
    private OfflinePlayer resolve(CommandContext<CommandSourceStack> ctx) {
        String arg = ctx.getArgument("player", String.class);
        CommandSender sender = ctx.getSource().getSender();
        Player online = Bukkit.getPlayerExact(arg);
        if (online != null) {
            return online;
        }
        try {
            UUID uuid = UUID.fromString(arg);
            OfflinePlayer byUuid = Bukkit.getOfflinePlayer(uuid);
            if (byUuid.hasPlayedBefore() || byUuid.isOnline()) {
                return byUuid;
            }
            send(sender, "No player with UUID " + arg + " has ever joined this server.",
                    NamedTextColor.RED);
            return null;
        } catch (IllegalArgumentException ignored) {
            // Not a UUID; fall through to the known-player list.
        }
        for (OfflinePlayer known : Bukkit.getOfflinePlayers()) {
            if (arg.equalsIgnoreCase(known.getName())) {
                return known;
            }
        }
        send(sender, "Unknown player '" + arg
                + "': they must be online or have joined this server before.",
                NamedTextColor.RED);
        return null;
    }

    private static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d);
    }

    // ---- subcommands --------------------------------------------------

    private int add(CommandContext<CommandSourceStack> ctx, double multiplier) {
        OfflinePlayer target = resolve(ctx);
        if (target == null) {
            return 0;
        }
        String name = target.getName() != null ? target.getName() : target.getUniqueId().toString();
        plugin.manager().set(target.getUniqueId(), multiplier, name);
        send(ctx.getSource().getSender(), "MobBoost: " + name + " is now boosted at "
                + fmt(multiplier) + "x.", NamedTextColor.GREEN);
        return 1;
    }

    private int remove(CommandContext<CommandSourceStack> ctx) {
        OfflinePlayer target = resolve(ctx);
        if (target == null) {
            return 0;
        }
        String name = target.getName() != null ? target.getName() : target.getUniqueId().toString();
        if (plugin.manager().remove(target.getUniqueId())) {
            send(ctx.getSource().getSender(), "MobBoost: " + name + " is no longer boosted.",
                    NamedTextColor.GREEN);
            return 1;
        }
        send(ctx.getSource().getSender(), "MobBoost: " + name + " had no per-player entry.",
                NamedTextColor.YELLOW);
        return 0;
    }

    private int set(CommandContext<CommandSourceStack> ctx, double multiplier) {
        OfflinePlayer target = resolve(ctx);
        if (target == null) {
            return 0;
        }
        String name = target.getName() != null ? target.getName() : target.getUniqueId().toString();
        plugin.manager().set(target.getUniqueId(), multiplier, name);
        send(ctx.getSource().getSender(), "MobBoost: " + name + " is now boosted at "
                + fmt(multiplier) + "x.", NamedTextColor.GREEN);
        return 1;
    }

    private int list(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        Map<UUID, BoostManager.Entry> entries = plugin.manager().entries();
        if (entries.isEmpty()) {
            send(sender, "MobBoost: no per-player entries. Use /mobboost add <player> [multiplier].",
                    NamedTextColor.YELLOW);
            return 1;
        }
        send(sender, "MobBoost: " + entries.size() + " boosted player(s):");
        for (Map.Entry<UUID, BoostManager.Entry> e : entries.entrySet()) {
            send(sender, "  " + e.getValue().name() + " (" + e.getKey() + ") - "
                    + fmt(e.getValue().multiplier()) + "x");
        }
        return 1;
    }

    private int infoSelf(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            return list(ctx);
        }
        double mult = plugin.manager().effectiveMultiplier(player);
        send(sender, "MobBoost: you are boosted at " + fmt(mult) + "x ("
                + plugin.manager().source(player) + ").");
        return 1;
    }

    private int infoOther(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        OfflinePlayer target = resolve(ctx);
        if (target == null) {
            return 0;
        }
        String name = target.getName() != null ? target.getName() : target.getUniqueId().toString();
        if (target instanceof Player online) {
            send(sender, "MobBoost: " + name + " is boosted at "
                    + fmt(plugin.manager().effectiveMultiplier(online)) + "x ("
                    + plugin.manager().source(online) + ").");
        } else {
            BoostManager.Entry e = plugin.manager().entries().get(target.getUniqueId());
            if (e != null) {
                send(sender, "MobBoost: " + name + " (offline) has a per-player entry at "
                        + fmt(e.multiplier()) + "x.");
            } else {
                send(sender, "MobBoost: " + name + " (offline) has no per-player entry; "
                        + "the permission boost only applies while they are online.");
            }
        }
        return 1;
    }

    private int countSelf(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            send(sender, "MobBoost: /mobboost count needs a player name from console.",
                    NamedTextColor.RED);
            return 0;
        }
        return countFor(sender, player);
    }

    private int countOther(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        String arg = ctx.getArgument("player", String.class);
        Player target = Bukkit.getPlayerExact(arg);
        if (target == null) {
            send(sender, "MobBoost: player '" + arg + "' is not online.", NamedTextColor.RED);
            return 0;
        }
        return countFor(sender, target);
    }

    private int countFor(CommandSender sender, Player player) {
        Map<SpawnCategory, Integer> counts = plugin.booster().countNearby(player);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        send(sender, "MobBoost: " + total + " living mobs within "
                + (int) plugin.config().spawnRadius + " blocks of " + player.getName() + ":");
        for (Map.Entry<SpawnCategory, Integer> e : counts.entrySet()) {
            send(sender, "  " + e.getKey() + ": " + e.getValue());
        }
        return 1;
    }

    private int reload(CommandContext<CommandSourceStack> ctx) {
        plugin.reload();
        send(ctx.getSource().getSender(), "MobBoost: config reloaded ("
                + plugin.manager().entries().size() + " per-player entries).",
                NamedTextColor.GREEN);
        return 1;
    }

    private int debug(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        BoostConfig cfg = plugin.config();
        SpawnStats s = plugin.stats();
        send(sender, "MobBoost " + plugin.getPluginMeta().getVersion()
                + " - default " + fmt(cfg.defaultMultiplier) + "x, permission "
                + fmt(cfg.permissionMultiplier) + "x, tick every " + cfg.tickIntervalTicks
                + " ticks, " + fmt(cfg.baseAttemptsPerSecond) + " attempts/s per 1x, radius "
                + (int) cfg.spawnRadius + ", duplicate natural=" + cfg.duplicateNaturalSpawns
                + " spawner=" + cfg.duplicateSpawnerSpawns);
        send(sender, "Stats: ticks=" + s.ticks + " attempts=" + s.attempts
                + " supplemental=" + s.supplementalSpawned + " naturalSeen=" + s.naturalSeen
                + " duplicates=" + s.duplicatesSpawned + " suppressedByCap=" + s.suppressedByCap
                + " failedLocation=" + s.failedLocation);
        for (Player p : Bukkit.getOnlinePlayers()) {
            double mult = plugin.manager().effectiveMultiplier(p);
            if (mult <= 1.0) {
                continue;
            }
            Map<SpawnCategory, Integer> counts = plugin.booster().countNearby(p);
            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            send(sender, "  " + p.getName() + ": " + fmt(mult) + "x ("
                    + plugin.manager().source(p) + "), " + total + " mobs nearby " + counts);
        }
        return 1;
    }
}
