package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRule;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * The caves round a dungeon's island, for its cave themes ({@link ThemeTable#pick(List, String, List, boolean, double,
 * double)}): every Trial Core stands on a surface island, so a Crystal Hollow, Lantern Hollow, Inverted Shelf or Deep
 * Breach is never the biome under the core itself. This samples the dimension's biome source (no chunk is loaded or read)
 * in a cylinder of {@code dungeons.caveThemeReach} round the core and {@code dungeons.caveThemeDepth} under it, never below
 * the deep layer's top (the deep layer lies under everything, so it would hand every dungeon its theme), and lists the
 * underground biomes (those a vertical biome rule claims) it meets, nearest first.
 */
public final class DungeonCaves {
    private DungeonCaves() {}

    /** The underground biome ids round {@code core} in {@code sl}, nearest first (empty where there are none or the search is off). */
    public static List<String> near(ServerLevel sl, BlockPos core) {
        return near(sl.getChunkSource().getGenerator().getBiomeSource(), sl.getChunkSource().randomState().sampler(), sl.getMinBuildHeight(), core);
    }

    /** As {@link #near(ServerLevel, BlockPos)} from the biome source alone (world gen plans an arena's look by it). */
    public static List<String> near(BiomeSource biomes, Climate.Sampler sampler, int minY, BlockPos core) {
        int reach = DungeonConfig.caveThemeReach();
        if (reach <= 0) return List.of();
        Set<String> underground = new HashSet<>();
        for (VerticalBiomeRule r : VerticalBiomeRules.GLOBAL.rules()) underground.add(r.id());
        if (underground.isEmpty()) return List.of();
        int step = Math.max(4, DungeonConfig.caveThemeStep());
        int top = core.getY() - 2;
        int bottom = Math.max(Math.max(minY, UnderConfig.biomeTop() + 1), core.getY() - DungeonConfig.caveThemeDepth());
        return near(underground, reach, step, top, bottom, (x, y, z) -> biomes.getNoiseBiome(QuartPos.fromBlock(core.getX() + x), QuartPos.fromBlock(y),
                QuartPos.fromBlock(core.getZ() + z), sampler).unwrapKey().map(k -> k.location().toString()).orElse(""));
    }

    /** The biome id at (dx, y, dz) from the core's column. */
    @FunctionalInterface
    public interface Sampler {
        String biome(int dx, int y, int dz);
    }

    /**
     * The ids in {@code underground} met in a cylinder of radius {@code reach} sampled every {@code step} blocks, from
     * {@code top} down to {@code bottom}, nearest (3D, from the core's column at {@code top}) first.
     */
    public static List<String> near(Set<String> underground, int reach, int step, int top, int bottom, Sampler at) {
        Map<String, Double> best = new HashMap<>();
        for (int dx = -reach; dx <= reach; dx += step)
            for (int dz = -reach; dz <= reach; dz += step) {
                double flat = (double) dx * dx + (double) dz * dz;
                if (flat > (double) reach * reach) continue;
                for (int y = top; y >= bottom; y -= step) {
                    String id = at.biome(dx, y, dz);
                    if (!underground.contains(id)) continue;
                    double d = flat + (double) (top - y) * (top - y);
                    best.merge(id, d, Math::min);
                    break; // the nearest in this column is the highest
                }
            }
        List<String> out = new ArrayList<>(best.keySet());
        out.sort((a, b) -> Double.compare(best.get(a), best.get(b)));
        return List.copyOf(out);
    }
}
