package com.mobboost;

import java.util.Random;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.SpawnCategory;

/**
 * Biome/dimension-appropriate mob tables for the supplemental spawner.
 * This is a curated approximation of vanilla's spawn lists (no NMS): the
 * duplication path is what guarantees exact vanilla mob types, since it
 * copies whatever vanilla itself just spawned.
 */
public class MobPicker {

    public enum Kind { SURFACE, CAVE, WATER }

    private static EntityType weighted(Random random, Object[][] table) {
        int total = 0;
        for (Object[] row : table) {
            total += (int) row[1];
        }
        int roll = random.nextInt(total);
        for (Object[] row : table) {
            roll -= (int) row[1];
            if (roll < 0) {
                return (EntityType) row[0];
            }
        }
        return (EntityType) table[table.length - 1][0];
    }

    /** Pick a mob type for a category in a given context, or null if that
     * category does not spawn naturally there. */
    public static EntityType pick(World world, SpawnCategory category, Kind kind, Random random) {
        World.Environment env = world.getEnvironment();
        if (env == World.Environment.NETHER) {
            if (category != SpawnCategory.MONSTER || kind == Kind.WATER) {
                return null;
            }
            return weighted(random, new Object[][]{
                    {EntityType.ZOMBIFIED_PIGLIN, 25}, {EntityType.PIGLIN, 15},
                    {EntityType.BLAZE, 12}, {EntityType.MAGMA_CUBE, 12},
                    {EntityType.HOGLIN, 12}, {EntityType.GHAST, 10},
                    {EntityType.WITHER_SKELETON, 8}, {EntityType.ENDERMAN, 6},
            });
        }
        if (env == World.Environment.THE_END) {
            return category == SpawnCategory.MONSTER && kind != Kind.WATER ? EntityType.ENDERMAN : null;
        }
        // Overworld.
        switch (category) {
            case MONSTER:
                if (kind == Kind.WATER) {
                    return EntityType.DROWNED;
                }
                if (kind == Kind.CAVE) {
                    return weighted(random, new Object[][]{
                            {EntityType.ZOMBIE, 24}, {EntityType.SKELETON, 20},
                            {EntityType.CREEPER, 18}, {EntityType.SPIDER, 16},
                            {EntityType.CAVE_SPIDER, 8}, {EntityType.ENDERMAN, 8},
                            {EntityType.SILVERFISH, 4}, {EntityType.WITCH, 2},
                    });
                }
                return weighted(random, new Object[][]{
                        {EntityType.ZOMBIE, 24}, {EntityType.SKELETON, 20},
                        {EntityType.CREEPER, 18}, {EntityType.SPIDER, 16},
                        {EntityType.ENDERMAN, 8}, {EntityType.WITCH, 4},
                        {EntityType.SLIME, 4}, {EntityType.DROWNED, 6},
                });
            case ANIMAL:
                if (kind != Kind.SURFACE) {
                    return null;
                }
                return weighted(random, new Object[][]{
                        {EntityType.COW, 20}, {EntityType.PIG, 20},
                        {EntityType.SHEEP, 20}, {EntityType.CHICKEN, 18},
                        {EntityType.RABBIT, 8}, {EntityType.HORSE, 5},
                        {EntityType.FOX, 3}, {EntityType.WOLF, 3},
                        {EntityType.DONKEY, 3},
                });
            case AMBIENT:
                return kind == Kind.CAVE ? EntityType.BAT : null;
            case WATER_ANIMAL:
                if (kind != Kind.WATER) {
                    return null;
                }
                return weighted(random, new Object[][]{
                        {EntityType.SQUID, 40}, {EntityType.SALMON, 20},
                        {EntityType.COD, 20}, {EntityType.TROPICAL_FISH, 15},
                        {EntityType.PUFFERFISH, 5},
                });
            case WATER_AMBIENT:
                if (kind != Kind.WATER) {
                    return null;
                }
                return weighted(random, new Object[][]{
                        {EntityType.TROPICAL_FISH, 50}, {EntityType.SALMON, 25},
                        {EntityType.COD, 25},
                });
            default:
                return null;
        }
    }
}
