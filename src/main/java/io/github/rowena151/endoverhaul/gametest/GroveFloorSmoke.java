package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Smoke check: the nearest Chorus Grove has young Parasols and fallen ones between its trees (Dec 23); the tour finds them the same way. */
public final class GroveFloorSmoke {
    private GroveFloorSmoke() {}

    /** How many chunks of grove were looked at, a block of each fallen trunk and the foot of each young tree, nearest first. */
    public record Floor(int chunks, List<BlockPos> fallen, List<BlockPos> young) {}

    static void check(ServerLevel end, ClusterLattice l) {
        var c = l.cluster(0, 0);
        int e = l.settings().endScale();
        int[] at = PatchSearch.nearest(l, c.centerX() * e, c.centerZ() * e, EndZones.Zone.GROVE, 24000, 20, (x, z) -> BiomeLifeSmoke.dryLand(end, x, z));
        if (at == null) throw new AssertionError("no Chorus Grove within 24000 End blocks of the spawn Eyrie");
        Floor f = look(end, l, at[0], at[1]);
        EndOverhaul.LOGGER.info("SMOKE Grove floor: {} chunks, {} fallen Parasols {}, {} young ones", f.chunks, f.fallen.size(), f.fallen, f.young.size());
        if (f.chunks >= 40 && f.young.isEmpty()) throw new AssertionError("no young Parasol in " + f.chunks + " chunks of grove");
        if (f.chunks >= 60 && f.fallen.isEmpty()) throw new AssertionError("no fallen Parasol in " + f.chunks + " chunks of grove");
    }

    /** Looks through the grove chunks round (x, z), outward, until there are enough of them. */
    public static Floor look(ServerLevel end, ClusterLattice l, int x, int z) {
        List<BlockPos> fallen = new ArrayList<>(), young = new ArrayList<>();
        int seen = 0;
        for (int ring = 0; ring <= 12 && seen < 120 && (seen < 40 || fallen.isEmpty() || young.isEmpty()); ring++)
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++) {
                    int cx = (x >> 4) + i, cz = (z >> 4) + j, mx = cx * 16 + 8, mz = cz * 16 + 8;
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring || EndBiomes.groveDepth(l, mx, mz) < GroveConfig.canopyMinDepth() || Double.isNaN(CaveBiomeDensity.ground(l, mx, mz))) continue;
                    seen++;
                    look(end, cx, cz, fallen, young);
                }
        return new Floor(seen, fallen, young);
    }

    private static void look(ServerLevel end, int cx, int cz, List<BlockPos> fallen, List<BlockPos> young) {
        var ch = end.getChunk(cx, cz);
        BlockPos lies = null;
        for (int s = 0; s < ch.getSectionsCount(); s++) {
            if (!ch.getSection(s).maybeHas(b -> b.is(ModChorusWood.CHORUS_PITH.get()))) continue;
            for (int k = 0; k < 4096; k++) {
                if (!ch.getSection(s).getBlockState(k & 15, k >> 8, k >> 4 & 15).is(ModChorusWood.CHORUS_PITH.get())) continue;
                BlockPos p = ch.getPos().getBlockAt(k & 15, ch.getMinBuildHeight() + s * 16 + (k >> 8), k >> 4 & 15);
                BlockState b = end.getBlockState(p);
                Direction.Axis axis = b.getValue(RotatedPillarBlock.AXIS);
                if (axis == Direction.Axis.Y) {
                    // a young tree stands on one block of Pith, its thin stem straight on that
                    if (end.getBlockState(p.above()).is(ModChorusWood.PITH_LIMB.get()) && end.getBlockState(p.below()).isSolid() && !end.getBlockState(p.below()).is(ModChorusWood.CHORUS_PITH.get())) young.add(p);
                    continue;
                }
                int run = 0; // roots are two long at most
                Direction way = Direction.get(Direction.AxisDirection.POSITIVE, axis);
                while (run < 6 && end.getBlockState(p.relative(way, run)).is(ModChorusWood.CHORUS_PITH.get())
                        && end.getBlockState(p.relative(way, run)).getValue(RotatedPillarBlock.AXIS) == axis) run++;
                if (run >= 6 && lies == null) lies = p.relative(way, 2);
            }
        }
        if (lies != null) fallen.add(lies);
    }
}
