package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import io.github.rowena151.endoverhaul.under.HangingWatersDressing;
import io.github.rowena151.endoverhaul.under.HangingWatersLife;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.Fluids;

/** The smoke test's check of the Hanging Waters (2026-12-22): a cairn lake stands where the maths puts it, stays up when disturbed, falls fall, and fish spawn. */
public final class HangingWatersSmoke {
    private HangingWatersSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    private static int[] origin(ClusterLattice l) {
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale();
        return new int[] {c.centerX() * e, c.centerZ() * e};
    }

    /** The cairn reef nearest the spawn Eyrie, or null within 20 cells. */
    @Nullable
    public static HangingWaters.Cairn nearestCairn(ClusterLattice l) {
        HangingWaters w = HangingWatersSource.waters(l);
        int q = w.settings().cairnCell(), ox = Math.floorDiv(origin(l)[0], q), oz = Math.floorDiv(origin(l)[1], q);
        for (int r = 0; r < 20; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r && w.cairn(ox + dx, oz + dz) != null) return w.cairn(ox + dx, oz + dz);
        return null;
    }

    /** The air bell nearest the spawn Eyrie, or null within 40 cells. */
    @Nullable
    public static HangingWaters.Bell nearestBell(ClusterLattice l) {
        HangingWaters w = HangingWatersSource.waters(l);
        int q = w.settings().bellCell(), ox = Math.floorDiv(origin(l)[0], q), oz = Math.floorDiv(origin(l)[1], q);
        for (int r = 0; r < 40; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r && w.bell(ox + dx, oz + dz) != null) return w.bell(ox + dx, oz + dz);
        return null;
    }

    /** A bell's air stays air though every drop round it is stirred, its walls stand, and there is light in it. */
    private static void bell(ServerLevel end, HangingWaters w, HangingWaters.Bell b) {
        load(end, b.x(), b.z(), 16);
        HangingWaters.Column c = new HangingWaters.Column();
        int reach = (int) b.r() + 2, air = 0, light = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int x = b.x() - reach; x <= b.x() + reach; x++)
                for (int z = b.z() - reach; z <= b.z() + reach; z++) {
                    w.column(x, z, c);
                    for (int y = b.mouth() - 1; y <= b.crown(); y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        var s = end.getBlockState(p);
                        if (pass == 0 && s.getFluidState().is(FluidTags.WATER)) s.getFluidState().tick(end, p);
                        if (pass == 0) continue;
                        if (c.air(y)) {
                            require(s.getFluidState().isEmpty(), "water in the air bell at " + p);
                            air++;
                        } else if (w.rock(c, x, y, z)) require(s.isSolidRender(end, p), "a hole in the air bell's rock at " + p + ": " + s);
                        if (s.is(io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT.get())) light++;
                    }
                }
        }
        BlockPos under = new BlockPos(b.x(), b.air() - 1, b.z());
        require(end.getFluidState(under).isSource(), "no water under the air bell at " + under);
        require(light > 0, "no light in the air bell at " + under);
        EndOverhaul.LOGGER.info("SMOKE air bell at {}: {} blocks of air, {} lights", under, air, light);
    }

    /** The column nearest the spawn Eyrie that passes {@code want}, looked for every {@code step} blocks out to 3000; null if none. */
    @Nullable
    public static BlockPos nearest(ClusterLattice l, int step, Predicate<HangingWaters.Column> want) {
        int[] o = origin(l);
        for (int r = 0; r * step < 3000; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = o[0] + dx * step, z = o[1] + dz * step;
                    if (want.test(HangingWatersSource.column(l, x, z))) return new BlockPos(x, 0, z);
                }
        return null;
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        HangingWaters w = HangingWatersSource.waters(l);
        if (!w.settings().enabled()) return;
        HangingWaters.Cairn cairn = nearestCairn(l);
        require(cairn != null, "no cairn lake within 20 cells of the spawn Eyrie");
        load(end, cairn.x(), cairn.z(), 24);
        BlockPos well = new BlockPos(cairn.x(), cairn.floor() + 1, cairn.z());
        int urns = 0;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos at = well.offset(dx, 0, dz);
                boolean urn = end.getBlockState(at).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get());
                require(urn == HangingWatersDressing.urnAt(cairn, dx, dz), "the wrong thing in the cairn's well at " + at + ": " + end.getBlockState(at));
                if (!urn) continue;
                urns++;
                require(end.getFluidState(at).is(FluidTags.WATER) && end.getBlockEntity(at) instanceof DecoratedPotBlockEntity pot && pot.getLootTable() != null && pot.getLootTable().location().equals(EndOverhaul.id("pots/drowned_cairn"))
                        && end.getServer().reloadableRegistries().getLootTable(pot.getLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "nothing in the cairn's urn at " + at);
            }
        require(urns == HangingWatersDressing.urns(cairn), urns + " urns in the cairn at " + well);
        SmokeTest.noOverworldFurniture(end, "the drowned cairn", well.offset(-8, -2, -8), well.offset(8, 8, 8));
        HangingWaters.Column c = new HangingWaters.Column();
        w.column(cairn.x(), cairn.z(), c);
        BlockPos top = new BlockPos(cairn.x(), c.top - 1, cairn.z()), under = new BlockPos(cairn.x(), c.bottom, cairn.z());
        require(end.getBlockState(top).is(Blocks.WATER) && end.getBlockState(top.above()).isAir(), "the lake's surface at " + top + " is " + end.getBlockState(top));
        require(end.getFluidState(under).is(FluidTags.WATER) && end.getBlockState(under.below()).isAir(), "the lake's underside at " + under + " is " + end.getBlockState(under));
        require(end.getBiome(top).is(UnderBiomes.WATERS_KEY), "the lake's biome is " + end.getBiome(top).unwrapKey().orElse(null));

        // stirred at every face, not a drop gets out
        int stirred = 0;
        for (BlockPos p : BlockPos.betweenClosed(cairn.x() - 20, w.settings().bottomMin(), cairn.z() - 20, cairn.x() + 20, w.ceiling(), cairn.z() + 20)) {
            var f = end.getFluidState(p);
            if (!f.is(FluidTags.WATER)) continue;
            for (Direction d : Direction.values()) {
                BlockPos to = p.relative(d);
                if (d == Direction.UP || !end.getBlockState(to).isAir()) continue;
                f.tick(end, p.immutable());
                stirred++;
                require(end.getBlockState(to).isAir(), "the lake leaks from " + p + " to " + to + ": " + end.getBlockState(to));
            }
        }
        require(stirred > 50, "only " + stirred + " open faces round the cairn lake");

        // the End's own plants only (Rowen, 2026-12-22: no Overworld kelp), and enough of them
        int tendrils = 0;
        for (BlockPos p : BlockPos.betweenClosed(cairn.x() - 20, w.settings().bottomMin(), cairn.z() - 20, cairn.x() + 20, w.ceiling(), cairn.z() + 20)) {
            var s = end.getBlockState(p);
            require(!s.is(Blocks.KELP) && !s.is(Blocks.KELP_PLANT) && !s.is(Blocks.SEAGRASS) && !s.is(Blocks.SEA_PICKLE), "an Overworld plant at " + p + ": " + s);
            if (!s.is(io.github.rowena151.endoverhaul.registry.ModWorldgen.VOID_TENDRIL.get())) continue;
            require(s.canSurvive(end, p), "a tendril holds on to nothing at " + p + ": " + s);
            tendrils++;
        }
        EndOverhaul.LOGGER.info("SMOKE Void Tendrils round the cairn lake: {}", tendrils);
        require(tendrils > 20, "only " + tendrils + " Void Tendrils round the cairn lake");

        // scooped out of its underside, a block fills up again for good
        end.setBlockAndUpdate(under, Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 3; i++) {
            for (Direction d : Direction.values()) if (d != Direction.DOWN) end.getFluidState(under.relative(d)).tick(end, under.relative(d));
            end.getFluidState(under).tick(end, under);
        }
        require(end.getFluidState(under).isSource() && end.getBlockState(under.below()).isAir(), "a scoop from the underside at " + under + " left " + end.getBlockState(under));

        if (w.settings().bellChance() > 0) {
            HangingWaters.Bell b = nearestBell(l);
            require(b != null, "no air bell within 40 cells of the spawn Eyrie");
            bell(end, w, b);
        }

        BlockPos fall = nearest(l, 2, k -> k.falls() && k.fallTop - k.fallBottom >= 4);
        String fallMsg = "none near";
        if (fall != null && DeepLayerDensity.layer(l).settings().enabled()) {
            load(end, fall.getX(), fall.getZ(), 0);
            w.column(fall.getX(), fall.getZ(), c);
            BlockPos first = fall.atY(c.fallTop - 1);
            var above = end.getFluidState(first.above());
            require(!above.is(FluidTags.WATER) || end.getFluidState(first).is(Fluids.FLOWING_WATER) || !end.getBlockState(first).isAir(), "no fall at " + first + ": " + end.getBlockState(first));
            fallMsg = first + " to y " + c.fallBottom;
        }
        load(end, cairn.x(), cairn.z(), Integer.getInteger("endoverhaul.lakeReach", 72)); // 190 saves enough round the lake for a film set (film/world.py)
        for (boolean squid : new boolean[] {false, true}) {
            int got = 0;
            for (int i = 0; i < 80 && got == 0; i++) {
                var all = HangingWatersLife.trySpawnNear(end, top, squid, false);
                got += all.size();
                all.forEach(net.minecraft.world.entity.Entity::discard);
            }
            require(got > 0, "no " + (squid ? "Glow Squid" : "fish") + " would spawn round the lake at " + top);
        }
        for (var kind : io.github.rowena151.endoverhaul.waterkin.WaterKinSpawner.kinds()) {
            int got = 0;
            for (int i = 0; i < 120 && got == 0; i++) {
                var all = io.github.rowena151.endoverhaul.waterkin.WaterKinSpawner.trySpawnNear(end, top, kind, false);
                got += all.size();
                all.forEach(net.minecraft.world.entity.Entity::discard);
            }
            require(got > 0, "no " + kind.type() + " would spawn round the lake at " + top);
        }
        EndOverhaul.LOGGER.info("SMOKE hanging waters: cairn lake at {} (well {}, {} urns), {} faces hold, fall {}", top, well, urns, stirred, fallMsg);
    }

    private static void load(ServerLevel end, int x, int z, int r) {
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }
}
