package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * End arrival room, centered on 8 × a lattice point where frames land you: a satellite island's (with the broken frame
 * and chained portal half) or, with {@code eyrie: true}, the Eyrie's, where the main stronghold's portal arrives.
 */
public class ArrivalRoomStructure extends Structure {
    public static final MapCodec<ArrivalRoomStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i), Codec.BOOL.optionalFieldOf("eyrie", false).forGetter(s -> s.eyrie)).apply(i, ArrivalRoomStructure::new));

    private final boolean eyrie;

    public ArrivalRoomStructure(StructureSettings settings, boolean eyrie) {
        super(settings);
        this.eyrie = eyrie;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        int e = l.settings().endScale();
        int cx = ctx.chunkPos().getMiddleBlockX(), cz = ctx.chunkPos().getMiddleBlockZ();
        int x, z;
        if (eyrie) {
            Cluster c = l.nearestCluster(cx / (double) e, cz / (double) e);
            x = c.centerX() * e;
            z = c.centerZ() * e;
        } else {
            Satellite s = l.nearestSatellite(cx / (double) e, cz / (double) e);
            x = s.x() * e;
            z = s.z() * e;
        }
        if ((x >> 4) != ctx.chunkPos().x || (z >> 4) != ctx.chunkPos().z) return Optional.empty();
        int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (y < 10) return Optional.empty(); // no island under the point
        long seed = ctx.seed();
        BlockPos center = new BlockPos(x, y - 1, z);
        // A satellite's extra Rift Gates (V1-F): a waystone for each just outside the room, on the side it leads to.
        java.util.List<io.github.rowena151.endoverhaul.rift.RiftExtras.Extra> extras = eyrie ? java.util.List.of()
                : io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(l, l.nearestSatellite(x / (double) e, z / (double) e));
        BlockPos court = eyrie || !io.github.rowena151.endoverhaul.config.EndOverhaulConfig.arrivalCourt() ? null : courtSite(ctx, x, y, z, extras);
        return Optional.of(new GenerationStub(center, b -> {
            b.addPiece(new ArrivalRoomPiece(center, seed, eyrie));
            if (court != null) b.addPiece(new ArrivalCourtPiece(court, seed, ArrivalCourtPiece.turnFor(courtSide(x, z, court))));
            for (var ex : extras) {
                // On the highest ground under its 3x3 (a block proud of it), so it never sits in a pit.
                int wy = Integer.MIN_VALUE;
                for (int[] d : new int[][] {{0, 0}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}})
                    wy = Math.max(wy, ctx.chunkGenerator().getFirstOccupiedHeight(ex.nearX() + d[0], ex.nearZ() + d[1], Heightmap.Types.WORLD_SURFACE_WG,
                            ctx.heightAccessor(), ctx.randomState()));
                // Over a gap in the island the waystone stands level with the room, on a footing.
                if (wy < 10 || Math.abs(wy - y) > 12) wy = y;
                b.addPiece(new RiftWaystonePiece(new BlockPos(ex.nearX(), wy, ex.nearZ()), seed, ex, false, false));
            }
        }));
    }

    /** Blocks round a satellite's centre its arrival room, the court before it (corners too) and the ring of waystones take up. */
    public static int reach() {
        var c = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftExtraSettings();
        return Math.max(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.arrivalCourtDistance() + ArrivalCourtPiece.R + 5, c.ring() + 5);
    }

    /** The sides a court is tried on, in order: before the room's south door first, then east, west and behind it. */
    private static final net.minecraft.core.Direction[] COURT_SIDES = {net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST,
            net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.NORTH};

    /**
     * Where the arrival court stands (its avenue's middle, on its standing level): {@code arrivalCourt.distance} from
     * the room on the first side, in {@link #COURT_SIDES}' order, that has island ground under its middle and round it
     * within {@code arrivalCourt.maxStep} of the room's floor, and no waystone within the court's reach. Null if none
     * does. Reads only the chunk generator's heights (thread safe, no level).
     */
    private static BlockPos courtSite(GenerationContext ctx, int x, int y, int z, java.util.List<io.github.rowena151.endoverhaul.rift.RiftExtras.Extra> extras) {
        int d = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.arrivalCourtDistance(), step = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.arrivalCourtStep();
        sides:
        for (net.minecraft.core.Direction side : COURT_SIDES) {
            int cx = x + side.getStepX() * d, cz = z + side.getStepZ() * d;
            for (var ex : extras) if (Math.hypot(ex.nearX() - cx, ex.nearZ() - cz) < ArrivalCourtPiece.R + 4) continue sides;
            int h = ctx.chunkGenerator().getFirstOccupiedHeight(cx, cz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (h < 10 || Math.abs(h - y) > step) continue;
            for (int[] o : new int[][] {{5, 0}, {-5, 0}, {0, 5}, {0, -5}}) {
                int ho = ctx.chunkGenerator().getFirstOccupiedHeight(cx + o[0], cz + o[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                if (ho < 10 || Math.abs(ho - h) > step + 4) continue sides;
            }
            return new BlockPos(cx, h, cz);
        }
        return null;
    }

    /** The side of the room (at x, z) the court at {@code court} stands on. */
    private static net.minecraft.core.Direction courtSide(int x, int z, BlockPos court) {
        int dx = court.getX() - x, dz = court.getZ() - z;
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST)
                : (dz < 0 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.SOUTH);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.ARRIVAL_ROOM.get();
    }
}
