package io.github.rowena151.endfilm;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.CrystalHollowFeature;
import io.github.rowena151.endoverhaul.under.MothLead;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** For stage.py ask: {@code "caves heart 3"} tells where the nearest three caves of a kind are, and {@code "plan"} and {@code "blocks"} what stands in any place. */
final class Caves {
    private Caves() {}

    /** Server thread. The {@code most} caves of a kind (any part of its name) nearest the first Eyrie: middle, room, shaft and what it is known for. */
    static String sites(MinecraftServer server, ServerLevel end, String name, int most) {
        ClusterLattice lat = EndLattice.get(server);
        CaveSites all = CaveBiomeDensity.sites(lat);
        Cluster c = lat.cluster(0, 0);
        int e = lat.settings().endScale(), ox = c.centerX() * e, oz = c.centerZ() * e;
        StringBuilder out = new StringBuilder();
        for (int k = 0; k < all.kinds().size(); k++) {
            CaveSites.Kind kind = all.kinds().get(k);
            if (!kind.id().contains(name)) continue;
            List<CaveSites.Site> found = new ArrayList<>();
            int cx = Math.floorDiv(ox, kind.cell()), cz = Math.floorDiv(oz, kind.cell());
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) {
                CaveSites.Site s = all.site(k, cx + x, cz + z);
                if (s != null) found.add(s);
            }
            found.sort(Comparator.comparingDouble(s -> Math.hypot(s.x() - ox, s.z() - oz)));
            for (CaveSites.Site s : found.subList(0, Math.min(most, found.size()))) {
                double[] lip = CaveSites.axis(s, s.top() + 20);
                out.append(String.format(java.util.Locale.ROOT, "%s: middle [%d, %d, %d], reaches %.0f by %.0f, roof at y %d; its shaft comes down at x %d z %d, and is at x %.0f z %.0f 20 blocks higher",
                        kind.id(), s.x(), s.floor(), s.z(), s.rx(), s.rz(), s.top(), s.sx(), s.sz(), lip[0], lip[1]));
                if (kind.id().endsWith("lantern_hollow")) {
                    end.getChunk(s.x() >> 4, s.z() >> 4);
                    out.append("; niche ").append(MothLead.niche(end, s));
                }
                if (kind.id().endsWith("crystal_hollow")) for (var q : CrystalHollowFeature.crystals(s))
                    out.append(String.format(java.util.Locale.ROOT, "\n  crystal from %.0f %.0f %.0f to %.0f %.0f %.0f, %.1f thick", q.x(), q.y(), q.z(),
                            q.x() + q.ux() * q.length(), q.y() + q.uy() * q.length(), q.z() + q.uz() * q.length(), q.radius() * 2));
                out.append('\n');
            }
        }
        return out.isEmpty() ? "no such cave" : out.toString();
    }

    /** A plan of the floor round a place, north up: each column's floor nearest under y + 3, as steps from y (0 to 9 up, a to z down), # rock, ~ liquid, . a drop. */
    static String plan(ServerLevel end, int x0, int y0, int z0, int r) {
        StringBuilder out = new StringBuilder("x " + (x0 - r) + " to " + (x0 + r) + ", rows from z " + (z0 - r) + "\n");
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int z = z0 - r; z <= z0 + r; z++) {
            for (int x = x0 - r; x <= x0 + r; x++) {
                end.getChunk(x >> 4, z >> 4);
                int y = y0 + 3;
                char is = '.';
                if (!open(end, m.set(x, y, z))) is = '#';
                else for (; y > y0 - 26; y--) {
                    BlockState b = end.getBlockState(m.set(x, y - 1, z));
                    if (!b.getFluidState().isEmpty()) { is = '~'; break; }
                    if (!open(end, m)) { is = y >= y0 ? (char) ('0' + y - y0) : (char) ('a' + y0 - y - 1); break; }
                }
                out.append(is);
            }
            out.append("  z ").append(z).append('\n');
        }
        return out.toString();
    }

    private static boolean open(ServerLevel end, BlockPos p) {
        return end.getBlockState(p).getCollisionShape(end, p).isEmpty();
    }

    /** The nearest forty blocks round a place with {@code id} in their names. */
    static String blocks(ServerLevel end, int x0, int y0, int z0, int r, String id) {
        List<BlockPos> found = new ArrayList<>();
        for (int x = x0 - r; x <= x0 + r; x++) for (int z = z0 - r; z <= z0 + r; z++) {
            end.getChunk(x >> 4, z >> 4);
            for (int y = y0 - r; y <= y0 + r; y++) {
                BlockPos p = new BlockPos(x, y, z);
                if (BuiltInRegistries.BLOCK.getKey(end.getBlockState(p).getBlock()).getPath().contains(id)) found.add(p);
            }
        }
        BlockPos o = new BlockPos(x0, y0, z0);
        found.sort(Comparator.comparingDouble(p -> p.distSqr(o)));
        StringBuilder out = new StringBuilder(found.size() + " found\n");
        for (BlockPos p : found.subList(0, Math.min(40, found.size()))) out.append(p.getX()).append(' ').append(p.getY()).append(' ').append(p.getZ()).append("  ").append(end.getBlockState(p)).append('\n');
        return out.toString();
    }
}
