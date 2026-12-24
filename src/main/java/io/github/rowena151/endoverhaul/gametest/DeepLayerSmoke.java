package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.CragConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.Crag;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.under.FallenCrags;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's deep-layer check (plan Dec 21): a slab stands where the maths puts it, in a biome of the deep, with Void Slate and a spout through it. */
public final class DeepLayerSmoke {
    private DeepLayerSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** The nearest hollow is open, roofed over, and has its heap with Hoard Crystal in the middle. */
    private static String hollow(ServerLevel end, ClusterLattice l, DeepLayer layer, int ox, int oz) {
        if (layer.forms().hollowChance() <= 0) return "off";
        for (int r = 0; r < 60; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    DeepLayer.Hollow h = Math.max(Math.abs(dx), Math.abs(dz)) == r ? layer.hollow(ox + dx, oz + dz) : null;
                    if (h == null) continue;
                    int x = (int) Math.floor(h.x()), z = (int) Math.floor(h.z()), hoard = 0;
                    for (int cx = (x - 4) >> 4; cx <= (x + 4) >> 4; cx++)
                        for (int cz = (z - 4) >> 4; cz <= (z + 4) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
                    BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                    for (int ix = -3; ix <= 3; ix++)
                        for (int iz = -3; iz <= 3; iz++)
                            for (int y = 0; y < 5; y++) if (end.getBlockState(m.set(x + ix, (int) h.floor() + y, z + iz)).is(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get())) hoard++;
                    int free = 0, most = 0; // over the heap in its middle there is room to stand
                    for (int y = (int) Math.floor(h.floor()); y <= h.floor() + h.height(); y++) {
                        free = end.getBlockState(m.set(x, y, z)).isSolidRender(end, m) ? 0 : free + 1;
                        most = Math.max(most, free);
                    }
                    require(most >= 2, "the hollow at " + h + " is not open");
                    boolean roof = false;
                    for (int y = -2; y < 6; y++) roof |= end.getBlockState(m.set(x, (int) Math.floor(h.floor() + h.height()) + y, z)).isSolidRender(end, m);
                    require(roof, "the hollow at " + h + " has no roof");
                    require(hoard > 0, "no Hoard Crystal in the hollow at " + h);
                    return "at " + x + " " + (int) h.floor() + " " + z + " with " + hoard + " Hoard Crystal";
                }
        throw new IllegalStateException("no hollow within 60 cells");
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
                    if (slab == null && !sl.spout() && layer.hollow(ox + dx, oz + dz) == null && col[1] - col[0] >= 2 && FallenCrags.nearest(l, (int) sl.x(), (int) sl.z(), 24, null) == null) slab = sl; // plain rock in the middle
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
        // a tear pool sinks at most two blocks into the top and leaves air over it: then the rock under the pool counts
        int pool = 0;
        while (pool < 3 && !io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(end.getFluidState(new BlockPos(x, topY - pool, z)))
                && end.getBlockState(new BlockPos(x, topY - pool, z)).isAir()) pool++;
        if (io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(end.getFluidState(new BlockPos(x, topY - pool, z)))) topY -= pool + 1;
        var top = end.getBlockState(new BlockPos(x, topY, z));
        require(top.is(ModGround.VOID_SLATE.get()) || top.is(ModGround.COBBLED_VOID_SLATE.get()) || top.is(ModUnder.ABYSS_MOSS.get()) || top.is(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get()),
                "the slab top at " + x + " " + topY + " " + z + " is " + top + ", not Void Slate or Abyss Moss");
        var biome = end.getBiome(new BlockPos(x, mid, z));
        require(io.github.rowena151.endoverhaul.under.UnderBiomes.deep(biome), "the slab's biome is " + biome.unwrapKey().orElse(null));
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
        EndOverhaul.LOGGER.info("SMOKE deep layer: slab at {} {} (y {}..{}), spout {}, tide line {}, hollow {}", x, z, col[0], col[1], spoutMsg, tideMsg, hollow(end, l, layer, ox, oz));
    }

    /** A Peeled finds footing round a player on a shoal, on dry rock in the deep, never too many; and a frog comes to a shoal's pool. */
    public static void life(ServerLevel end, ClusterLattice l) {
        DeepLayer layer = DeepLayerDensity.layer(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = layer.settings().cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        double[] col = new double[2];
        BlockPos on = null;
        for (int r = 0; r < 40 && on == null; r++)
            for (int dx = -r; dx <= r && on == null; dx++)
                for (int dz = -r; dz <= r && on == null; dz++) {
                    DeepLayer.Slab sl = Math.max(Math.abs(dx), Math.abs(dz)) == r ? layer.slab(ox + dx, oz + dz) : null;
                    if (sl == null || sl.r() < 12) continue;
                    layer.column((int) sl.x(), (int) sl.z(), col);
                    if (col[1] - col[0] >= 3) on = new BlockPos((int) sl.x(), (int) Math.ceil(col[1]), (int) sl.z());
                }
        require(on != null, "no wide shoal near the spawn Eyrie");
        for (int cx = (on.getX() - 60) >> 4; cx <= (on.getX() + 60) >> 4; cx++)
            for (int cz = (on.getZ() - 60) >> 4; cz <= (on.getZ() + 60) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        java.util.List<net.minecraft.world.entity.Entity> came = new java.util.ArrayList<>();
        int tries = 0;
        for (; tries < 400 && came.size() < io.github.rowena151.endoverhaul.config.HushedConfig.peeledCap(); tries++) {
            var p = io.github.rowena151.endoverhaul.under.DeepSpawner.peeledNear(end, on, false);
            if (p == null) continue;
            came.add(p);
            BlockPos feet = p.blockPosition();
            require(end.getFluidState(feet).isEmpty() && end.getFluidState(feet.below()).isEmpty() && io.github.rowena151.endoverhaul.under.UnderBiomes.deep(end.getBiome(feet)), "a Peeled at " + feet);
        }
        int peeled = came.size();
        // (a cap turned to 0 asks for none)
        require(peeled > 0 || io.github.rowena151.endoverhaul.config.HushedConfig.peeledCap() == 0, "no Peeled round the shoal at " + on + " in " + tries + " tries");
        came.forEach(net.minecraft.world.entity.Entity::discard);
        int frogs = 0;
        long began = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            var f = io.github.rowena151.endoverhaul.under.DeepSpawner.frogNear(end, on, false);
            if (f != null) {
                frogs++;
                f.discard();
            }
        }
        long each = (System.nanoTime() - began) / 100_000;
        int pools = 0;
        for (BlockPos p : BlockPos.betweenClosed(on.getX() - 60, io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL + 1, on.getZ() - 60, on.getX() + 60, 0, on.getZ() + 60))
            if (end.getFluidState(p).isSource() && io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(end.getFluidState(p))) pools++;
        // a frog by the first natural pool that has a dry rim, or where the shoals here have none, by one let into them for the check
        io.github.rowena151.endoverhaul.pond.TearFrog frog = null;
        for (BlockPos p : BlockPos.betweenClosed(on.getX() - 60, io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL + 2, on.getZ() - 60, on.getX() + 60, 0, on.getZ() + 60))
            if (frog == null && end.getFluidState(p).isSource() && io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(end.getFluidState(p)))
                frog = io.github.rowena151.endoverhaul.under.DeepSpawner.frogAt(end, p.immutable());
        for (int i = 0; frog == null && i < 81; i++) {
            BlockPos.MutableBlockPos top = on.offset(i % 9 - 4, 6, i / 9 - 4).mutable();
            while (end.getBlockState(top).isAir() && top.getY() > end.getMinBuildHeight()) top.move(net.minecraft.core.Direction.DOWN);
            var was = end.getBlockState(top);
            if (!was.isSolidRender(end, top)) continue;
            end.setBlock(top, io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
            frog = io.github.rowena151.endoverhaul.under.DeepSpawner.frogAt(end, top);
            end.setBlock(top, was, 2);
        }
        require(frog != null, "no Tear Frog would sit by a pool round " + on + " (" + pools + " blocks of pool)");
        frog.discard();
        EndOverhaul.LOGGER.info("SMOKE deep life round {}: {} Peeled in {} tries; {} blocks of pool, a frog at one in {} of 100 looks, {} microseconds each", on, peeled, tries, pools, frogs, each);
    }

    /** The crag of one kind nearest the spawn Eyrie, or null within {@code reach} blocks. */
    @Nullable
    public static FallenCrags.Site nearestCrag(ClusterLattice l, Crag.Kind kind, int reach) {
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        return FallenCrags.nearest(l, c0.centerX() * e, c0.centerZ() * e, reach, kind);
    }

    /** One crag of each kind lies where the maths puts it, whole across its chunks, with what it carries. */
    public static void crags(ServerLevel end, ClusterLattice l) {
        if (CragConfig.chance() <= 0) return;
        for (Crag.Kind kind : Crag.Kind.values()) {
            if (kind == Crag.Kind.RUIN && CragConfig.ruinShare() <= 0 || kind == Crag.Kind.SPLIT && CragConfig.splitShare() <= 0) continue;
            FallenCrags.Site s = nearestCrag(l, kind, 1500);
            require(s != null, "no fallen crag with " + kind + " within 1500 blocks");
            Crag c = s.crag();
            int x0 = (int) Math.floor(c.x()), z0 = (int) Math.floor(c.z()), reach = c.reach(), want = 0, there = 0, carried = 0, furrow = 0;
            for (int cx = (x0 - reach) >> 4; cx <= (x0 + reach) >> 4; cx++) for (int cz = (z0 - reach) >> 4; cz <= (z0 + reach) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            var other = new java.util.ArrayList<String>();
            String where = " of the " + kind + " crag at " + x0 + " " + s.y() + " " + z0;
            for (BlockPos p : BlockPos.betweenClosed(x0 - reach, s.y() - Crag.SUNK, z0 - reach, x0 + reach, s.y() + 20, z0 + reach)) {
                var st = end.getBlockState(p);
                if (p.getY() >= s.y() && c.at(p.getX(), p.getY() - s.y(), p.getZ()) != Crag.Part.NONE) {
                    want++;
                    if (st.isSolidRender(end, p)) there++;
                    else other.add(st.getBlock().getDescriptionId() + " " + p.toShortString());
                }
                if (st.is(ModGround.COBBLED_VOID_SLATE.get())) furrow++;
                if (switch (kind) {
                    case WILD -> st.is(Blocks.CHORUS_PLANT) || st.is(Blocks.CHORUS_FLOWER);
                    case RUIN -> end.getBlockEntity(p) instanceof DecoratedPotBlockEntity pot && pot.getLootTable() != null;
                    case SPLIT -> st.is(ModHoard.HOARD_CRYSTAL.get());
                }) carried++;
            }
            require(there > want * 0.97, "only " + there + " of " + want + " blocks" + where + ", instead " + other);
            require(carried > 0, "nothing on top" + where);
            require(furrow > 20, "only " + furrow + " blocks of broken slate round the foot" + where);
            EndOverhaul.LOGGER.info("SMOKE fallen crag {} at {} {} {}: {} blocks, {} carried, {} broken slate", kind, x0, s.y(), z0, there, carried, furrow);
        }
    }
}
