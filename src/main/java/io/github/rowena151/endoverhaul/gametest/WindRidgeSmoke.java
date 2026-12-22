package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.terrain.WindRidge;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.RoughWastesFeature;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Smoke check: the End Wastes' wind ridges, carved chunk by chunk, come out whole (Dec 22). */
final class WindRidgeSmoke {
    private WindRidgeSmoke() {}

    static void check(ServerLevel end, ClusterLattice l) {
        var c0 = l.cluster(0, 0);
        double sx = c0.centerX() * l.settings().endScale(), sz = c0.centerZ() * l.settings().endScale();
        List<WindRidge> all = new ArrayList<>();
        WindRidge.near(OpenLandConfig.ridges(), l.seed(), sx, sz, 8000, all);
        all.sort(Comparator.comparingDouble(r -> Math.hypot(r.x() - sx, r.z() - sz)));
        int seen = 0, tried = 0;
        for (WindRidge r : all) {
            if (seen >= 4 || tried >= 60) break;
            int cx = (int) Math.floor(r.x()), cz = (int) Math.floor(r.z());
            // most lie over the void: the maths tells before any chunk is loaded
            if (!RoughWastesFeature.inWastes(l, r) || Double.isNaN(CaveBiomeDensity.ground(l, cx, cz)) || !RoughWastesFeature.stands(end, l, r)) continue;
            tried++;
            if (land(end, cx, cz) == Integer.MIN_VALUE) continue;
            // the columns whose top is a half block, by chunk: how many the maths asks for, how many there are
            Map<Long, int[]> chunks = new HashMap<>();
            int asked = 0, found = 0;
            for (int x = cx - WindRidge.REACH; x <= cx + WindRidge.REACH; x++)
                for (int z = cz - WindRidge.REACH; z <= cz + WindRidge.REACH; z++) {
                    int up = 0;
                    List<WindRidge> here = new ArrayList<>();
                    if (r.halves(x, z) <= 0) continue;
                    WindRidge.near(OpenLandConfig.ridges(), l.seed(), x, z, WindRidge.REACH * 1.5, here);
                    for (WindRidge o : here) if (RoughWastesFeature.stands(end, l, o)) up = Math.max(up, o.halves(x, z));
                    int y = (up & 1) == 1 ? land(end, x, z) : Integer.MIN_VALUE;
                    if (y == Integer.MIN_VALUE) continue;
                    int[] n = chunks.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), k -> new int[2]);
                    n[0]++;
                    asked++;
                    if (end.getBlockState(new BlockPos(x, y, z)).is(ModEndStone.END_STONE_SLAB.get())) {
                        n[1]++;
                        found++;
                    }
                }
            if (asked < 20) continue; // most of it over the void
            seen++;
            EndOverhaul.LOGGER.info("SMOKE wind ridge at {}, {}: {} of {} half steps stand, over {} chunks", cx, cz, found, asked, chunks.size());
            SmokeTest.require(found >= asked * 0.7, "only " + found + " of " + asked + " half steps of the wind ridge at " + cx + ", " + cz + " stand");
            chunks.forEach((k, n) -> SmokeTest.require(n[0] < 8 || n[1] > 0, "the wind ridge at " + cx + ", " + cz + " stops short at chunk " + new ChunkPos(k)));
        }
        SmokeTest.require(seen > 0, "no wind ridge on land among the " + tried + " nearest the spawn Eyrie");
    }

    /** The top block of the island at (x, z), a half block counted, with thick End Stone under it; or MIN_VALUE. */
    private static int land(ServerLevel end, int x, int z) {
        end.getChunk(x >> 4, z >> 4);
        int y = SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
        if (y < 40) return Integer.MIN_VALUE;
        for (int k = 1; k <= 7; k++) if (!end.getBlockState(new BlockPos(x, y - k, z)).is(Blocks.END_STONE) && !end.getBlockState(new BlockPos(x, y - k, z)).is(io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get())) return Integer.MIN_VALUE;
        return y;
    }
}
