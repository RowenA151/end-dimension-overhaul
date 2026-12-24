package io.github.rowena151.endoverhaul.rift;

import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import java.util.OptionalDouble;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/**
 * Which way somebody faces who steps out of one of the End's own Rift Gates: toward what the gate leads to (the dragon's
 * hill, a dungeon's way in, a Keeper's hall, a well), not wherever they happened to look on the other side. A gate a
 * player has set or moved turns nobody.
 */
public final class ArrivalView {
    private ArrivalView() {}

    /** The yaw for somebody arriving at {@code stand} by the half on {@code side} of {@code pair}, at {@code gate}; empty: keep theirs. */
    public static OptionalDouble yaw(ServerLevel level, BlockPos gate, Vec3 stand, RiftNetwork.Pair pair, int side) {
        if (pair.half(side).moved()) return OptionalDouble.empty();
        Vec3 to = target(level, gate, pair, side);
        if (to == null || Math.hypot(to.x - stand.x, to.z - stand.z) < 1.5) return OptionalDouble.empty();
        return OptionalDouble.of(Mth.wrapDegrees(Math.toDegrees(Math.atan2(to.z - stand.z, to.x - stand.x)) - 90));
    }

    private static Vec3 target(ServerLevel level, BlockPos gate, RiftNetwork.Pair pair, int side) {
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        if (pair.lattice() != null) {
            Satellite s = RiftLattice.fromRef(l, pair.lattice());
            if (side == RiftNetwork.SATELLITE_SIDE) return new Vec3(s.x() * e, 0, s.z() * e); // the arrival room's middle
            Cluster c = l.cluster(s.cell());
            return new Vec3(c.centerX() * e, 0, c.centerZ() * e);
        }
        if (pair.extra() == null) return null;
        if (side == 0) { // back at a satellite's waystone: the arrival room
            Satellite s = RiftExtras.satellite(l, pair.extra());
            return s == null ? null : new Vec3(s.x() * e, 0, s.z() * e);
        }
        return inside(level, gate);
    }

    /** The way into the structure a half stands at or beside; a trial dungeon's is its stair. */
    private static Vec3 inside(ServerLevel level, BlockPos gate) {
        StructureStart best = null;
        double least = Double.MAX_VALUE;
        var ids = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (StructureStart st : level.structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(gate), s -> {
            var id = ids.getKey(s);
            return id != null && id.getNamespace().equals(io.github.rowena151.endoverhaul.EndOverhaul.MODID);
        })) {
            BoundingBox b = st.getBoundingBox();
            double d = Math.hypot(gap(gate.getX(), b.minX(), b.maxX()), gap(gate.getZ(), b.minZ(), b.maxZ()));
            if (d <= 8 && d < least) {
                least = d;
                best = st;
            }
        }
        if (best == null) return null;
        for (var p : best.getPieces())
            if (p instanceof TrialHallsPiece h && (h.kind() == TrialHalls.Kind.FLIGHT || h.kind() == TrialHalls.Kind.WELL)) return Vec3.atCenterOf(h.inside().getCenter());
        return Vec3.atCenterOf(best.getBoundingBox().getCenter());
    }

    private static int gap(int v, int min, int max) {
        return v < min ? min - v : Math.max(0, v - max);
    }
}
