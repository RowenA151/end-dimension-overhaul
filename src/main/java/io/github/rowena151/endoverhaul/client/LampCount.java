package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * Dev only: how many lamps a pack that traces every glowing block has round the camera, by block, before and after
 * {@link SharedLamps}. Such a pack's frame costs by the lamp (about 0.03 ms on Rowen's desktop), so this finds slow places
 * without a graphics card. On the tour's log under a pack with "voxel" in its name.
 */
final class LampCount {
    private LampCount() {}

    /** The middle of the section with the most lamps at the last stop, for a look at it; null before the first. */
    @Nullable
    static volatile BlockPos thickest;

    static void log(String stop, int chunks) {
        Minecraft mc = Minecraft.getInstance();
        if (!SharedLamps.on() || mc.level == null) return;
        BlockPos cam = mc.gameRenderer.getMainCamera().getBlockPosition();
        Map<String, int[]> found = new TreeMap<>();
        thickest = null;
        int[] all = new int[3]; // lamps before sharing, after, and the most in one section
        for (int cx = -chunks; cx <= chunks; cx++) for (int cz = -chunks; cz <= chunks; cz++) {
            LevelChunk c = mc.level.getChunkSource().getChunk((cam.getX() >> 4) + cx, (cam.getZ() >> 4) + cz, false);
            if (c != null) for (int s = 0; s < c.getSectionsCount(); s++) if (c.getSection(s).maybeHas(LampCount::lamp)) section(c, s, found, all);
        }
        EndOverhaul.LOGGER.info("TOUR LAMPS {}: {} of {}: {}", stop, all[1], all[0], found.entrySet().stream().sorted((a, b) -> b.getValue()[1] - a.getValue()[1]).limit(6)
                .map(e -> e.getKey() + " " + e.getValue()[1] + "/" + e.getValue()[0] + " (most at " + e.getValue()[3] + " " + e.getValue()[4] + " " + e.getValue()[5] + ")")
                .collect(Collectors.joining(", ")));
    }

    private static boolean lamp(BlockState s) {
        return s.getLightEmission() >= SharedLamps.LAMP;
    }

    private static void section(LevelChunk c, int s, Map<String, int[]> found, int[] all) {
        SharedLamps.Section shared = new SharedLamps.Section();
        Set<BlockPos> lit = new HashSet<>();
        Map<int[], Integer> here = new HashMap<>();
        for (int i = 0; i < 4096; i++) {
            BlockState state = c.getSection(s).getBlockState(i & 15, i >> 8, i >> 4 & 15);
            if (!lamp(state)) continue;
            BlockPos at = new BlockPos(c.getPos().getMinBlockX() + (i & 15), (c.getSectionYFromSectionIndex(s) << 4) + (i >> 8), c.getPos().getMinBlockZ() + (i >> 4 & 15));
            boolean open = false;
            for (Direction d : Direction.values()) open |= !c.getLevel().getBlockState(at.relative(d)).isSolidRender(c.getLevel(), at.relative(d));
            if (!open) continue; // not drawn
            int[] n = found.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), k -> new int[6]); // lamps before sharing, after, and the most in one section with its middle
            n[0]++;
            all[0]++;
            SharedLamps.Told told = shared.lamp(c.getLevel(), state, at, true);
            if (told == null || told.light() < SharedLamps.LAMP || !lit.add(told.lamp().immutable())) continue;
            n[1]++;
            all[1]++;
            here.merge(n, 1, Integer::sum);
        }
        int lamps = lit.size();
        if (lamps > all[2]) {
            all[2] = lamps;
            thickest = new BlockPos(c.getPos().getMiddleBlockX(), (c.getSectionYFromSectionIndex(s) << 4) + 8, c.getPos().getMiddleBlockZ());
        }
        here.forEach((n, many) -> {
            if (many <= n[2]) return;
            n[2] = many;
            n[3] = c.getPos().getMiddleBlockX();
            n[4] = (c.getSectionYFromSectionIndex(s) << 4) + 8;
            n[5] = c.getPos().getMiddleBlockZ();
        });
    }
}
