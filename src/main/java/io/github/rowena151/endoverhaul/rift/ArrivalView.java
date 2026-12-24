package io.github.rowena151.endoverhaul.rift;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import java.util.OptionalDouble;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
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
            int[] hill = DragonArena.perch(l.cluster(s.cell()), e, EndOverhaulConfig.perchOffset()); // the cluster's middle is the portal home
            return new Vec3(hill[0], 0, hill[1]);
        }
        if (pair.extra() == null) return null;
        if (side == 0) { // back at a satellite's waystone: the arrival room
            Satellite s = RiftExtras.satellite(l, pair.extra());
            return s == null ? null : new Vec3(s.x() * e, 0, s.z() * e);
        }
        return inside(level, gate);
    }

    /** The way into the structure whose piece a half stands in or beside; a trial dungeon's is its stair. */
    private static Vec3 inside(ServerLevel level, BlockPos gate) {
        StructureStart best = null;
        int least = 9;
        var ids = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (StructureStart st : level.structureManager().startsForStructure(new ChunkPos(gate), s -> {
            var id = ids.getKey(s);
            return id != null && id.getNamespace().equals(EndOverhaul.MODID);
        }))
            for (var p : st.getPieces()) {
                int d = gap(p.getBoundingBox(), gate); // the nearest room: a whole dungeon's box spans land that isn't its own
                if (d >= least) continue;
                least = d;
                best = st;
            }
        if (best == null) return null;
        BlockPos stair = null;
        for (var p : best.getPieces())
            if (p instanceof TrialHallsPiece h && (h.kind() == TrialHalls.Kind.FLIGHT || h.kind() == TrialHalls.Kind.WELL)) {
                BlockPos c = h.inside().getCenter();
                if (stair == null || c.distSqr(gate) < stair.distSqr(gate)) stair = c;
            }
        return Vec3.atCenterOf(stair != null ? stair : best.getBoundingBox().getCenter());
    }

    /** Blocks between a box and a block along the axis they are farthest apart on; 0 inside it. */
    private static int gap(BoundingBox b, BlockPos p) {
        return Math.max(gap(p.getX(), b.minX(), b.maxX()), Math.max(gap(p.getY(), b.minY(), b.maxY()), gap(p.getZ(), b.minZ(), b.maxZ())));
    }

    private static int gap(int v, int min, int max) {
        return v < min ? min - v : Math.max(0, v - max);
    }
}
