package com.minecwork.orescanner.scan;

import com.minecwork.orescanner.config.Config;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Walks the blocks around a point and counts what is in the configured ore list.
 *
 * <p>All of this runs on the thread that owns the world (the main thread for the events that reach
 * it), because it reads live blocks. {@link #scan(Location, Config)} therefore stays cheap by
 * design: one pass, no allocation per block, and a hard cap so a misconfigured radius cannot turn
 * one right-click into millions of lookups.
 */
public final class OreScanner {

    /** Ore blocks found, already grouped by material, ordered by count descending. */
    public record Result(Map<Material, Integer> counts, int total, boolean truncated) {

        public boolean isEmpty() {
            return total == 0;
        }

        /** Entries sorted by count descending, then by name for a stable output. */
        public List<Map.Entry<Material, Integer>> sorted() {
            List<Map.Entry<Material, Integer>> entries = new ArrayList<>(counts.entrySet());
            entries.sort((a, b) -> {
                int byCount = Integer.compare(b.getValue(), a.getValue());
                return byCount != 0 ? byCount : a.getKey().name().compareTo(b.getKey().name());
            });
            return entries;
        }
    }

    private OreScanner() {
    }

    public static Result scan(Location center, Config config) {
        Map<Material, Integer> counts = new EnumMap<>(Material.class);
        World world = center.getWorld();
        if (world == null) {
            return new Result(counts, 0, false);
        }

        int radius = config.radius();
        int radiusSquared = radius * radius;
        int maxBlocks = config.maxBlocks();
        boolean sphere = config.sphere();

        int baseX = center.getBlockX();
        int baseY = center.getBlockY();
        int baseZ = center.getBlockZ();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight() - 1;

        int lookedAt = 0;
        int total = 0;
        boolean truncated = false;

        for (int dx = -radius; dx <= radius && !truncated; dx++) {
            for (int dz = -radius; dz <= radius && !truncated; dz++) {
                if (sphere && dx * dx + dz * dz > radiusSquared) {
                    continue;
                }
                for (int dy = -radius; dy <= radius; dy++) {
                    if (sphere && dx * dx + dy * dy + dz * dz > radiusSquared) {
                        continue;
                    }
                    if (lookedAt >= maxBlocks) {
                        truncated = true;
                        break;
                    }
                    lookedAt++;

                    int y = baseY + dy;
                    if (y < minY || y > maxY) {
                        continue;
                    }
                    Block block = world.getBlockAt(baseX + dx, y, baseZ + dz);
                    Material type = block.getType();
                    if (config.ores().contains(type)) {
                        counts.merge(type, 1, Integer::sum);
                        total++;
                    }
                }
            }
        }

        return new Result(counts, total, truncated);
    }
}
