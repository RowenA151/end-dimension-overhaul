package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Smoke check: the Void Kelp Forest grows tall kelp in its groves, whole where it crosses from chunk to chunk (Dec 23). */
final class KelpGroveSmoke {
    private KelpGroveSmoke() {}

    static void check(ServerLevel end, ClusterLattice l) {
        if (KelpBellConfig.towersPerChunk() < 1 || KelpBellConfig.groveShare() < 0.2) return;
        // rough ground's own shaping runs outside the domains only, and must look past kelp that reaches over a chunk's edge
        grove(end, l, false);
        grove(end, l, true);
    }

    private static void grove(ServerLevel end, ClusterLattice l, boolean domain) {
        String where = domain ? "in a domain" : "outside the domains";
        var c0 = l.cluster(0, 0);
        double sx = c0.centerX() * l.settings().endScale(), sz = c0.centerZ() * l.settings().endScale();
        // the maths finds grove ground over an island's middle before any chunk is loaded
        int[] at = PatchSearch.nearest(l, sx, sz, EndZones.Zone.DEEP, 80000, 40, (x, z) -> {
            if (EndBiomes.inDomain(l, x, z) != domain) return false;
            for (int k = 0; k < 9; k++) {
                int gx = (int) x + (k % 3 - 1) * 16, gz = (int) z + (k / 3 - 1) * 16;
                if (!io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(l.seed(), gx, gz) || !KelpCrownFeature.grove(l.seed(), gx, gz) || Double.isNaN(CaveBiomeDensity.ground(l, gx, gz))) return false;
            }
            // kelp keeps off a structure's ground: the grove by an End City is bare, as it should be
            for (int k = 0; k < 9; k++)
                if (end.getChunk(((int) x >> 4) + k % 3 - 1, ((int) z >> 4) + k / 3 - 1, ChunkStatus.STRUCTURE_REFERENCES, true).hasAnyStructureReferences()) return false;
            return true;
        });
        SmokeTest.require(at != null, "no grove of the Void Kelp Forest lies on land " + where + " within 80,000 blocks");
        int cx = at[0] >> 4, cz = at[1] >> 4;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) end.getChunk(cx + i, cz + j);
        int high = 0, loose = 0, ways = 0, onto = 0;
        Set<Long> chunks = new HashSet<>();
        for (int x = (cx - 1) * 16; x < (cx + 2) * 16; x++)
            for (int z = (cz - 1) * 16; z < (cz + 2) * 16; z++) {
                double ground = CaveBiomeDensity.ground(l, x, z);
                if (Double.isNaN(ground)) continue;
                int strand = 0;
                for (int y = (int) ground + 2; y < ground + KelpBellConfig.towerMax() + 6; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = end.getBlockState(p);
                    if (s.is(ModWorldgen.VOID_TENDRIL.get())) {
                        if (++strand == KelpBellConfig.towerMin() - 4) ways++;
                        if (!s.canSurvive(end, p)) loose++;
                    } else {
                        if (strand >= KelpBellConfig.towerMin() - 4) for (Direction d : Direction.Plane.HORIZONTAL) { // off its upper end onto the crown
                            BlockPos b = p.below(3).relative(d);
                            if (!end.getBlockState(b).is(ModWorldgen.TENDRIL_MAT.get()) || end.getBlockState(b.above()).isSolid() || end.getBlockState(b.above(2)).isSolid()) continue;
                            onto++;
                            break;
                        }
                        strand = 0;
                    }
                    if (!s.is(ModWorldgen.TENDRIL_MAT.get()) || y < ground + KelpBellConfig.towerMin() - 2) continue;
                    high++;
                    chunks.add(ChunkPos.asLong(x >> 4, z >> 4));
                }
            }
        EndOverhaul.LOGGER.info("SMOKE kelp grove {} at {}, {}: {} blocks of tall kelp's crowns over {} of 9 chunks, {} ways up, {} of them onto a crown", where, at[0], at[1], high, chunks.size(), ways, onto);
        SmokeTest.require(high > 60 && chunks.size() >= 2 && onto > 0, "the kelp grove " + where + " at " + at[0] + ", " + at[1] + " is thin: " + high + " crown blocks over " + chunks.size() + " chunks, " + onto + " ways up onto a crown");
        SmokeTest.require(loose == 0, loose + " tendrils in the kelp grove " + where + " at " + at[0] + ", " + at[1] + " hang from nothing");
    }
}
