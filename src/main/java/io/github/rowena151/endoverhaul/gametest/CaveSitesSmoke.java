package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The smoke test's look at the cave biomes near the spawn Eyrie, as generated: the island hosts most of each chamber
 * (columns it can't hold stay solid, {@link CaveBiomeDensity}), and the way in is open from the island top to the room.
 */
final class CaveSitesSmoke {
    private CaveSitesSmoke() {}

    /** Sites of each kind looked at ({@code -Dendoverhaul.caveSites} for a wider look). */
    private static final int EACH = Integer.getInteger("endoverhaul.caveSites", 2);
    /** The least share of a chamber's planned columns that must be open (a Weeping Grotto fills much of its own with its stair). */
    private static final double WHOLE = 0.75, STAIR = 0.3;
    /** How far over the chamber the way in is followed (past the island's top in most places), and the thickest thing in it that isn't a stop: a ledge or a root. */
    private static final int WAY_IN = 16, LEDGE = 2;

    static void check(ServerLevel end, ClusterLattice l) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        double ox = c0.centerX() * (double) e, oz = c0.centerZ() * (double) e;
        List<String> bad = new ArrayList<>();
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Kind kind = sites.kinds().get(k);
            List<CaveSites.Site> found = new ArrayList<>();
            int cx = Math.floorDiv((int) ox, kind.cell()), cz = Math.floorDiv((int) oz, kind.cell());
            for (int r = 0; r < 40 && found.size() < EACH; r++)
                for (int i = -r; i <= r; i++)
                    for (int j = -r; j <= r; j++) {
                        CaveSites.Site s = Math.max(Math.abs(i), Math.abs(j)) == r ? sites.site(k, cx + i, cz + j) : null;
                        if (s != null) found.add(s);
                    }
            found.sort(Comparator.comparingDouble(s -> Math.hypot(s.x() - ox, s.z() - oz)));
            if (found.isEmpty()) bad.add("no " + kind.id() + " within 40 cells of the spawn Eyrie");
            for (CaveSites.Site s : found.subList(0, Math.min(EACH, found.size()))) {
                String line = look(end, s, bad);
                EndOverhaul.LOGGER.info("SMOKE cave {} at {} {}, {} from the Eyrie: {}", kind.id(), s.x(), s.z(), (int) Math.hypot(s.x() - ox, s.z() - oz), line);
            }
        }
        if (!bad.isEmpty()) throw new IllegalStateException(String.join("; ", bad));
    }

    private static String look(ServerLevel end, CaveSites.Site s, List<String> bad) {
        int reach = 32;
        for (int cx = (s.x() - reach) >> 4; cx <= (s.x() + reach) >> 4; cx++)
            for (int cz = (s.z() - reach) >> 4; cz <= (s.z() + reach) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int planned = 0, open = 0;
        if (s.kind().breach() == null)
            for (int x = s.x() - reach; x <= s.x() + reach; x++)
                for (int z = s.z() - reach; z <= s.z() + reach; z++) {
                    double roof = CaveSites.roofAt(s, x, z);
                    if (roof < s.floor() + 5) continue;
                    planned++;
                    int air = 0;
                    for (int y = s.floor(); y <= roof; y++) if (!end.getBlockState(m.set(x, y, z)).isSolidRender(end, m)) air++;
                    if (air >= 3) open++;
                }
        double share = planned == 0 ? 1 : open / (double) planned;
        int run = 0, stop = 0;
        StringBuilder in = new StringBuilder();
        for (int y = s.top(); y <= s.top() + WAY_IN; y++) {
            double[] a = CaveSites.axis(s, y);
            m.set((int) Math.floor(a[0]), y, (int) Math.floor(a[1]));
            run = end.getBlockState(m).isSolidRender(end, m) ? run + 1 : 0;
            stop = Math.max(stop, run);
            if (run > 0) in.append(' ').append(y).append('=').append(end.getBlockState(m).getBlock().getDescriptionId());
        }
        String at = s.kind().id() + " at " + s.x() + " " + s.floor() + " " + s.z();
        if (share < (s.kind().form() == CaveSites.Form.PLAIN ? STAIR : WHOLE)) bad.add(at + " is only " + (int) (share * 100) + "% cut");
        if (stop > LEDGE) bad.add(at + ": its way in is blocked:" + in);
        return "floor " + s.floor() + ", top " + s.top() + ", " + (int) (share * 100) + "% of " + planned + " columns open, in the way in:" + in;
    }
}
