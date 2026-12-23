package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.ObsidianOutcropFeature;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Smoke check: waves of frozen glass stand in the Obsidian Wastes, open underneath (Dec 23); the tour finds them the same way. */
public final class GlassWaveSmoke {
    private GlassWaveSmoke() {}

    /** How many chunks could have had one, and the ground under the crest of each that stands, nearest first. */
    public record Waves(int chunks, List<BlockPos> standing) {}

    static void check(ServerLevel end, ClusterLattice l) {
        var c = l.cluster(0, 0);
        int e = l.settings().endScale();
        int[] at = PatchSearch.nearest(l, c.centerX() * e, c.centerZ() * e, EndZones.Zone.OBSIDIAN, 24000, 20, (x, z) -> BiomeLifeSmoke.dryLand(end, x, z));
        if (at == null) throw new AssertionError("no Obsidian Wastes within 24000 End blocks of the spawn Eyrie");
        Waves w = look(end, l, at[0], at[1], 3);
        EndOverhaul.LOGGER.info("SMOKE waves of glass: {} standing of {} chunks that might have one: {}", w.standing.size(), w.chunks, w.standing);
        if (w.chunks >= 40 && w.standing.isEmpty()) throw new AssertionError("no wave of glass in " + w.chunks + " chunks that might have one");
    }

    /** Looks through the Obsidian Wastes' chunks round (x, z), outward, until {@code enough} waves are found. */
    public static Waves look(ServerLevel end, ClusterLattice l, int x, int z, int enough) {
        List<BlockPos> out = new ArrayList<>();
        int seen = 0;
        for (int ring = 0; ring <= 24 && seen < 60 && out.size() < enough; ring++)
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++) {
                    int cx = (x >> 4) + i, cz = (z >> 4) + j, mx = cx * 16 + 8, mz = cz * 16 + 8;
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring || !ObsidianOutcropFeature.mayWave(end.getSeed(), cx, cz)
                            || EndBiomes.patchDepth(l, mx, mz, EndZones.Zone.OBSIDIAN) <= 0 || Double.isNaN(CaveBiomeDensity.ground(l, mx, mz))) continue;
                    seen++;
                    end.getChunk(cx, cz);
                    BlockPos p = new BlockPos(mx, SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, mx, mz) - 1, mz);
                    int roof = 0, open = 0;
                    boolean glass = false;
                    while (roof < 5 && !end.getBlockState(p).isAir()) {
                        glass = end.getBlockState(p).is(Blocks.OBSIDIAN) || end.getBlockState(p).is(Blocks.CRYING_OBSIDIAN);
                        roof++;
                        p = p.below();
                    }
                    while (glass && open < 10 && end.getBlockState(p).isAir()) {
                        open++;
                        p = p.below();
                    }
                    if (open >= 2 && open < 10) out.add(p);
                }
        return new Waves(seen, out);
    }
}
