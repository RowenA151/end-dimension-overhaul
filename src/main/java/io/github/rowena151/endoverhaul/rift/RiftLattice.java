package io.github.rowena151.endoverhaul.rift;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * The pre-placed satellite-to-Eyrie Rift Gate pairs: one per satellite, side 0 in the satellite's arrival room and
 * side 1 in a ring around the Eyrie's arrival room, facing that satellite. Ids and positions come from the lattice,
 * so world generation can place both halves without the registry and the registry can find them later. Pure Java.
 */
public final class RiftLattice {
    /** Radius of the ring of Eyrie halves around the Eyrie room's center (End blocks). */
    public static final int EYRIE_RING = 9;
    /** Offset of the satellite half from its arrival room's center (End blocks). */
    public static final int SAT_DX = -4, SAT_DZ = -4;

    private RiftLattice() {}

    public static UUID pairId(long seed, Satellite s) {
        return UUID.nameUUIDFromBytes(("endoverhaul:lattice:" + seed + ":" + s.cell().i() + ":" + s.cell().j() + ":" + s.index())
                .getBytes(StandardCharsets.UTF_8));
    }

    public static String ref(Satellite s) {
        return s.cell().i() + "," + s.cell().j() + "," + s.index();
    }

    public static Satellite fromRef(ClusterLattice l, String ref) {
        String[] p = ref.split(",");
        Cluster c = l.cluster(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
        return c.satellites().get(Integer.parseInt(p[2]));
    }

    /** End x, z of the satellite's half. */
    public static int[] satelliteHalf(Satellite s, int endScale) {
        return new int[] {s.x() * endScale + SAT_DX, s.z() * endScale + SAT_DZ};
    }

    /** End x, z of the Eyrie half paired with satellite {@code s} of cluster {@code c}. */
    public static int[] eyrieHalf(Cluster c, Satellite s, int endScale) {
        double a = Math.atan2(s.z() - c.centerZ(), s.x() - c.centerX());
        return new int[] {c.centerX() * endScale + (int) Math.round(Math.cos(a) * EYRIE_RING),
                c.centerZ() * endScale + (int) Math.round(Math.sin(a) * EYRIE_RING)};
    }
}
