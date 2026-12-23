package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.first.Wells;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.onlooker.CrystalBeds;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Smoke check: the Onlookers' crystal beds (docs/19) find room beside real First wells, with their eyes over them and sculk to go down to. */
final class CrystalBedSmoke {
    private CrystalBedSmoke() {}

    private static final int WELLS = 6;

    static void check(ServerLevel end) {
        List<FirstWellSites.Site> sites = EndLattice.wells(end.getSeed()).near(0, 0, 12000).stream().filter(s -> Wells.stands(end, s)).limit(WELLS).toList();
        if (sites.size() < 3) throw new AssertionError("only " + sites.size() + " wells within reach of the origin");
        int laid = 0, fed = 0;
        for (FirstWellSites.Site s : sites) {
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) end.getChunk((s.x() >> 4) + cx, (s.z() >> 4) + cz, ChunkStatus.FULL, true);
            BlockPos heart = null;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight() && heart == null; y++)
                if (end.getBlockState(m.set(s.x(), y, s.z())).is(ModFirst.WELL_HEART.get())) heart = m.immutable();
            if (heart == null) throw new AssertionError("no Heart at the well " + s.x() + "," + s.z());
            boolean found = CrystalBeds.found(end, heart);
            CrystalBeds.Bed bed = CrystalBeds.get(end).bed(heart);
            long crystals = bed.stones.stream().filter(p -> end.getBlockState(p).is(ModHoard.HOARD_CRYSTAL.get())).count();
            if (found) CrystalBeds.feed(end, bed);
            EndOverhaul.LOGGER.info("SMOKE crystal bed by the well at {}: {}, {} crystals, {} eyes, {} sculk", heart, found ? "at " + bed.centre : "no room", crystals, bed.eyes.size(), bed.sculk.size());
            if (found && crystals > 0) laid++;
            if (!bed.sculk.isEmpty()) fed++;
            bed.live(end).forEach(Onlooker::discard);
        }
        if (laid * 3 < sites.size() * 2) throw new AssertionError("only " + laid + " of " + sites.size() + " wells have room for a crystal bed");
        if (fed * 3 < sites.size() * 2) throw new AssertionError("only " + fed + " of " + sites.size() + " beds have sculk to feed on");
    }
}
