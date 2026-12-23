package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import io.github.rowena151.endoverhaul.worldgen.WaymarkArchWork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Blocks;

/** The Waymark Arches nearest the origin as they came out: collars, a lamp hung clear in the opening, a paved strip, a seat and its urn. */
final class WaymarkArchSmoke {
    /** Enough that some stand across the edge of the Wastes. */
    private static final int ARCHES = 24;

    private WaymarkArchSmoke() {}

    static void check(ServerLevel end, ClusterLattice l) {
        int cell = TerrainShapeConfig.features().cell(), reach = 6400 / cell;
        List<TallTerrain.Arch> all = new ArrayList<>();
        for (int i = -reach; i <= reach; i++)
            for (int j = -reach; j <= reach; j++)
                if (TallTerrainDensity.cell(l, TerrainShapeConfig.tallTerrain(), i, j, cell) instanceof TallTerrain.Arch a && a.waymark()) all.add(a);
        all.sort(Comparator.comparingDouble(a -> Math.hypot(a.x(), a.z())));
        int looked = 0, lamps = 0, collars = 0, arrows = 0, seats = 0, urns = 0;
        for (TallTerrain.Arch a : all) {
            if (looked++ >= ARCHES) break;
            int r = Mth.ceil(a.half() + a.thick() * 2), mx = Mth.floor(a.x()), mz = Mth.floor(a.z()), purpurHigh = 0, purpurLow = 0, seat = 0, urn = 0;
            for (int cx = (mx - r) >> 4; cx <= (mx + r) >> 4; cx++) for (int cz = (mz - r) >> 4; cz <= (mz + r) >> 4; cz++) end.getChunk(cx, cz);
            boolean lamp = false;
            List<BlockPos> stairs = new ArrayList<>();
            BlockPos urnAt = null;
            for (BlockPos p : BlockPos.betweenClosed(mx - r, (int) a.base() - 12, mz - r, mx + r, (int) a.maxY() + 4, mz + r)) {
                var b = end.getBlockState(p);
                if (b.isAir()) continue;
                boolean high = p.getY() > a.base() + a.rise() * 0.45;
                if (b.is(Blocks.PURPUR_BLOCK)) { if (high) purpurHigh++; else purpurLow++; }
                if (b.is(Blocks.END_STONE_BRICK_STAIRS)) stairs.add(p.immutable());
                if (b.is(ModEndStone.FIRST_URN.get()) && end.getBlockEntity(p) instanceof RandomizableContainer c && WaymarkArchWork.URN.equals(c.getLootTable())) {
                    urn++;
                    urnAt = p.immutable();
                }
                if (b.is(Blocks.CHAIN) && p.getX() == mx && p.getZ() == mz) lamp = true;
                if (b.is(ModTearPond.PALE_FROGLIGHT.get()) && p.getX() == mx && p.getZ() == mz)
                    SmokeTest.require(!end.getBlockState(p.north()).is(Blocks.END_STONE) && !end.getBlockState(p.east()).is(Blocks.END_STONE), "a lamp hangs in " + end.getBlockState(p.north()) + " and " + end.getBlockState(p.east()) + " at " + p.toShortString() + ", " + a);
            }
            SmokeTest.require(urn <= 1, urn + " urns at the arch at " + mx + ", " + mz);
            // the bench is the three stairs in a row beside its urn; other stairs near an arch are the First's road or a cairn
            if (urnAt != null) for (BlockPos p : stairs) if (p.getY() == urnAt.getY() && p.distManhattan(urnAt) <= 3) seat++;
            SmokeTest.require(urn == 0 || seat == 3, "a broken bench at " + mx + ", " + mz + ": " + seat + " seats by the urn, stairs at " + stairs);
            if (lamp) lamps++;
            if (purpurHigh >= 40) collars++;
            if (purpurLow >= 15) arrows++;
            if (seat > 0) seats++;
            urns += urn;
            EndOverhaul.LOGGER.info("SMOKE arch at {}, {}: lamp {}, purpur {} above and {} below, {} seats, {} urns", mx, mz, lamp, purpurHigh, purpurLow, seat, urn);
        }
        looked = Math.min(looked, ARCHES);
        SmokeTest.require(looked >= 5, "only " + looked + " Waymark Arches");
        SmokeTest.require(lamps >= looked / 2 && collars >= looked - 2 && arrows >= looked / 2 && seats >= looked / 2 && urns >= looked / 3,
                looked + " arches: " + lamps + " lamps, " + collars + " with collars, " + arrows + " arrows, " + seats + " seats, " + urns + " urns");
    }
}
