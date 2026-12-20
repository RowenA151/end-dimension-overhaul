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
    /** Radius of the ring of Eyrie halves around the Eyrie room's center (End blocks), up to nine satellites. */
    public static final int EYRIE_RING = 9;
    /** The ring's radius for ten or eleven satellites, so their 5x5 shrines still stand apart (and the widest it gets). */
    public static final int EYRIE_RING_WIDE = 11;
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

    /** The radius of cluster {@code c}'s ring of Eyrie halves: wider once more than nine satellites share it. */
    public static int eyrieRing(Cluster c) {
        return c.satellites().size() > 9 ? EYRIE_RING_WIDE : EYRIE_RING;
    }

    /**
     * End x, z of the Eyrie half paired with satellite {@code s} of cluster {@code c}: on the satellite's even spoke
     * (within a sixth of a spoke of the satellite's own bearing), so the halves stand evenly round the ring even with
     * eleven satellites.
     */
    public static int[] eyrieHalf(Cluster c, Satellite s, int endScale) {
        double a = c.spokeAngle(s.index());
        int ring = eyrieRing(c);
        return new int[] {c.centerX() * endScale + (int) Math.round(Math.cos(a) * ring),
                c.centerZ() * endScale + (int) Math.round(Math.sin(a) * ring)};
    }
}
