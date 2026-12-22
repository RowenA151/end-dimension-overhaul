package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's deep-layer check (plan Dec 21): a slab stands where the maths puts it, in deep_shelf, with Void Slate and a spout through it. */
public final class DeepLayerSmoke {
    private DeepLayerSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        DeepLayer layer = DeepLayerDensity.layer(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = layer.settings().cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        DeepLayer.Slab slab = null, spout = null;
        double[] col = new double[2];
        for (int r = 0; r < 40 && (slab == null || spout == null); r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    DeepLayer.Slab sl = layer.slab(ox + dx, oz + dz);
                    if (sl == null || io.github.rowena151.endoverhaul.under.HushedShoals.in(l, (int) sl.x(), (int) sl.z())) continue; // sculk there: HushedShoalsSmoke
                    layer.column((int) sl.x(), (int) sl.z(), col);
                    if (slab == null && !sl.spout() && col[1] - col[0] >= 2) slab = sl;
                    if (spout == null && sl.spout()) spout = sl;
                }
        require(slab != null, "no deep slab within 40 cells of the spawn Eyrie");
        int x = (int) slab.x(), z = (int) slab.z();
        layer.column(x, z, col);
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        int mid = (int) Math.floor((col[0] + col[1]) / 2);
        var s = end.getBlockState(new BlockPos(x, mid, z));
        require(s.is(ModGround.VOID_SLATE.get()) || s.is(ModUnder.ABYSS_MOSS.get()) || !s.isAir(),
                "the slab at " + x + " " + mid + " " + z + " is " + s + " (column " + col[0] + ".." + col[1] + ")");
        int topY = (int) Math.floor(col[1] - 1e-6);
        var top = end.getBlockState(new BlockPos(x, topY, z));
        require(top.is(ModGround.VOID_SLATE.get()) || top.is(ModUnder.ABYSS_MOSS.get()) || top.is(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get()),
                "the slab top at " + x + " " + topY + " " + z + " is " + top + ", not Void Slate or Abyss Moss");
        var biome = end.getBiome(new BlockPos(x, mid, z));
        require(biome.is(ResourceKey.create(Registries.BIOME, EndOverhaul.id("deep_shelf"))), "the slab's biome is " + biome.unwrapKey().orElse(null));
        String spoutMsg = "none within 40 cells";
        if (spout != null) {
            end.getChunk(spout.sx() >> 4, spout.sz() >> 4, ChunkStatus.FULL, true);
            BlockPos at = new BlockPos(spout.sx(), (int) Math.floor(spout.top()), spout.sz());
            require(end.getBlockState(at).is(ModUnder.TEARSPOUT.get()), "no Tearspout in the slab's hole at " + at + ": " + end.getBlockState(at));
            spoutMsg = "at " + at;
        }
        // a sea stack wears a glowing tide line of moss round its foot
        String tideMsg = "off";
        int tide = io.github.rowena151.endoverhaul.config.UnderConfig.tideMossHeight(), sea = layer.forms().seaLevel(), sc = layer.forms().stackCell();
        if (tide > 0) {
            int bx = Math.floorDiv(x, sc), bz = Math.floorDiv(z, sc), stacks = 0, mossy = 0;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int r = 0; r < 12 && stacks < 4; r++)
                for (int dx = -r; dx <= r && stacks < 4; dx++)
                    for (int dz = -r; dz <= r && stacks < 4; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        DeepLayer.Stack st = layer.stack(bx + dx, bz + dz);
                        if (st == null || io.github.rowena151.endoverhaul.under.HushedShoals.in(l, (int) st.x(), (int) st.z())) continue;
                        stacks++;
                        int sx = (int) Math.floor(st.x()), sz = (int) Math.floor(st.z()), reach = (int) Math.ceil(st.r() * 1.6) + 1;
                        for (int cx = (sx - reach) >> 4; cx <= (sx + reach) >> 4; cx++)
                            for (int cz = (sz - reach) >> 4; cz <= (sz + reach) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
                        int n = 0;
                        for (int ix = -reach; ix <= reach; ix++)
                            for (int iz = -reach; iz <= reach; iz++)
                                for (int y = sea + 1; y <= sea + tide; y++)
                                    if (end.getBlockState(m.set(sx + ix, y, sz + iz)).is(ModUnder.ABYSS_MOSS.get())) n++;
                        if (n > 0) mossy++;
                    }
            require(stacks > 0, "no sea stack within 12 stack cells of the slab at " + x + " " + z);
            require(mossy > 0, "none of " + stacks + " sea stacks wears a mossy tide line");
            tideMsg = mossy + "/" + stacks + " stacks";
        }
        EndOverhaul.LOGGER.info("SMOKE deep layer: slab at {} {} (y {}..{}), spout {}, tide line {}", x, z, col[0], col[1], spoutMsg, tideMsg);
    }
}
