package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DuskcapConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;

/** Smoke check: the nearest Duskcap Forest's groves hold fallen giants and fairy rings (Dec 23); the tour finds them the same way. */
public final class DuskcapFloorSmoke {
    private DuskcapFloorSmoke() {}

    /** What lies in the groves looked at: how many chunks of them, and a block of each fallen giant and fairy ring, nearest first. */
    public record Floor(int groves, List<BlockPos> fallen, List<BlockPos> rings) {}

    static void check(ServerLevel end, ClusterLattice l) {
        var c = l.cluster(0, 0);
        int e = l.settings().endScale();
        int[] at = PatchSearch.nearest(l, c.centerX() * e, c.centerZ() * e, EndZones.Zone.MUSHROOM, 24000, 20, (x, z) -> BiomeLifeSmoke.dryLand(end, x, z));
        if (at == null) throw new AssertionError("no Duskcap Forest island within 24000 End blocks of the spawn Eyrie");
        Floor f = look(end, l, at[0], at[1]);
        EndOverhaul.LOGGER.info("SMOKE Duskcap floor: {} grove chunks, {} fallen giants {}, {} fairy rings {}", f.groves, f.fallen.size(), f.fallen, f.rings.size(), f.rings);
        if (f.fallen.isEmpty() && f.rings.isEmpty() && f.groves >= 40) throw new AssertionError("neither a fallen giant nor a fairy ring in " + f.groves + " grove chunks near " + Arrays.toString(at));
    }

    /** Looks through the grove chunks round (x, z), outward, until there are enough of them and one of each. */
    public static Floor look(ServerLevel end, ClusterLattice l, int x, int z) {
        List<BlockPos> fallen = new ArrayList<>(), rings = new ArrayList<>();
        int seen = 0;
        for (int ring = 0; ring <= 14 && seen < 160 && (seen < 60 || fallen.isEmpty() || rings.isEmpty()); ring++)
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++) {
                    int cx = (x >> 4) + i, cz = (z >> 4) + j, mx = cx * 16 + 8, mz = cz * 16 + 8;
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring || EndBiomes.patchDepth(l, mx, mz, EndZones.Zone.MUSHROOM) < DuskcapConfig.groveMinDepth()
                            || Double.isNaN(CaveBiomeDensity.ground(l, mx, mz))) continue;
                    seen++;
                    look(end, cx, cz, fallen, rings);
                }
        return new Floor(seen, fallen, rings);
    }

    private static void look(ServerLevel end, int cx, int cz, List<BlockPos> fallen, List<BlockPos> rings) {
        var ch = end.getChunk(cx, cz);
        List<BlockPos> lying = new ArrayList<>(), sprouts = new ArrayList<>();
        boolean stems = false;
        for (int s = 0; s < ch.getSectionsCount(); s++) {
            if (!ch.getSection(s).maybeHas(b -> b.is(ModPatchBiomes.DUSKCAP_SPROUTS.get()) || b.is(ModPatchBiomes.DUSKCAP_STEM.get()))) continue;
            for (int k = 0; k < 4096; k++) {
                var b = ch.getSection(s).getBlockState(k & 15, k >> 8, k >> 4 & 15);
                BlockPos p = ch.getPos().getBlockAt(k & 15, ch.getMinBuildHeight() + s * 16 + (k >> 8), k >> 4 & 15);
                if (b.is(ModPatchBiomes.DUSKCAP_STEM.get()) && ch.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.MYCELIUM))
                    throw new AssertionError("mycelium under a Duskcap's stem, which will turn to dirt, at " + p.below().toShortString());
                if (b.is(ModPatchBiomes.DUSKCAP_SPROUTS.get())) sprouts.add(p);
                else if (!b.is(ModPatchBiomes.DUSKCAP_STEM.get())) continue;
                else if (b.getValue(RotatedPillarBlock.AXIS).isHorizontal()) lying.add(p);
                else stems = true;
            }
        }
        if (!lying.isEmpty()) {
            if (lying.size() < 30) throw new AssertionError("a fallen giant of only " + lying.size() + " blocks at " + lying.get(0).toShortString());
            fallen.add(lying.get(lying.size() / 2));
        } else if (!stems && sprouts.size() >= 20) rings.add(new BlockPos(cx * 16 + 8, sprouts.get(sprouts.size() / 2).getY(), cz * 16 + 8));
    }
}
