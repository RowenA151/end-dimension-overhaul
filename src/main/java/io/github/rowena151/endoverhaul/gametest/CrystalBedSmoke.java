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

    /** In a living dragon's domain a wild eye fades, but one that gathered XP flies out with it (Rowen 2026-12-28). */
    static void flyOut(ServerLevel end, int cx, int cz) {
        int x = cx + 40, z = cz, y = 200;
        for (int dx = -2; dx <= 14; dx++) for (int dz = -4; dz <= 4; dz++) end.getChunk((x >> 4) + dx, (z >> 4) + dz, ChunkStatus.FULL, true);
        if (!io.github.rowena151.endoverhaul.domain.Domains.isActive(end, x, z)) throw new AssertionError("no living domain at " + x + "," + z);
        Onlooker[] eyes = new Onlooker[2];
        for (int i = 0; i < 2; i++) {
            Onlooker o = eyes[i] = io.github.rowena151.endoverhaul.registry.ModOnlookers.ONLOOKER.get().create(end);
            o.moveTo(x + 0.5, y, z + 0.5 + i * 6, 0, 0);
            if (i == 0) o.gather(50);
            else o.setStray(50);
            end.addFreshEntity(o);
            for (int t = 0; t < 400 && !o.isRemoved(); t++) {
                o.tickCount++; // as the level does before it ticks one
                o.tick();
            }
        }
        double far = eyes[0].getX() - x;
        EndOverhaul.LOGGER.info("SMOKE onlooker in a living domain: the one with gathered XP is {} blocks farther out with {} XP, the other is {}", far, eyes[0].stray(), eyes[1].isRemoved() ? "gone" : "still there");
        try {
            if (eyes[0].isRemoved() || eyes[0].stray() != 50) throw new AssertionError("an Onlooker that gathered XP vanished in a living domain");
            if (far < 10) throw new AssertionError("an Onlooker with gathered XP does not fly out of a living domain: " + far + " blocks in 400 ticks");
            if (!eyes[1].isRemoved()) throw new AssertionError("an Onlooker that only came full stays in a living domain");
        } finally {
            for (Onlooker o : eyes) o.discard();
        }
    }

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
