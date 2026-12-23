package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What the Overworld's builders did in the First's old hall, where a satellite's return frame stands (docs/23), one story a room:
 * the masons ({@link #MASONS}) took down its pilasters for stone and were lifting a second frame when they stopped; the surveyors
 * ({@link #SURVEY}) laid the cluster out in its floor and measured from there; the ones who waited ({@link #WAITED}) kept the packs of
 * a party that had gone on, and set out a light for it. It shows in the side chapels, the south-east corner and the floor west of the frame,
 * always clear of the way from the frame to the door and to the gate's shrine.
 */
public final class ArrivalStory {
    private ArrivalStory() {}

    public static final int MASONS = 0, SURVEY = 1, WAITED = 2, STORIES = 3;
    /** The middle of the surveyors' chart, and how far it reaches from there. */
    static final int CHART_X = -3, CHART_Z = 0, CHART_DX = 2, CHART_DZ = 1;
    /** The back column of a side chapel, off the room's middle. */
    private static final int BACK = ArrivalRoomRuin.R + 2;

    static int of(ArrivalRoomPiece p) {
        return (int) (p.rand(930) * STORIES);
    }

    static void dress(ArrivalRoomPiece p, ArrivalRoomRuin.Plan plan) {
        int story = of(p);
        // The main work is in the west chapel where there is one, what is left over in the other.
        int main = plan.chapelW() ? -1 : 1;
        boolean both = plan.chapelW() && plan.chapelE();
        switch (story) {
            case MASONS -> {
                masons(p, main);
                if (both) drums(p, -main);
                derrick(p);
                cutting(p, plan);
            }
            case SURVEY -> {
                stand(p, main);
                if (both) shelves(p, -main);
                chart(p);
                staff(p, plan);
            }
            default -> {
                vigil(p, main);
                if (both) grave(p, -main);
                packs(p, plan);
            }
        }
    }

    // ---- the masons ----

    /** Courses stacked for a wall, and the purpur they came out of. */
    private static void masons(ArrivalRoomPiece p, int side) {
        int x = side * BACK;
        p.set(x, 1, -1, b(Blocks.END_STONE_BRICKS));
        p.set(x, 2, -1, b(Blocks.END_STONE_BRICKS));
        p.set(x, 3, -1, slab(Blocks.END_STONE_BRICK_SLAB, false));
        p.set(x, 1, 0, b(Blocks.END_STONE_BRICKS));
        p.set(x, 2, 0, slab(Blocks.END_STONE_BRICK_SLAB, false));
        p.set(x, 1, 1, drum(Direction.Axis.Z));
        p.set(x - side, 1, 1, slab(Blocks.END_STONE_BRICK_SLAB, false));
    }

    /** One of the First's pilasters taken down and laid out in its parts, its capital last. */
    private static void drums(ArrivalRoomPiece p, int side) {
        int x = side * BACK;
        p.set(x, 1, -1, drum(Direction.Axis.Z));
        p.set(x, 1, 0, drum(Direction.Axis.Z));
        p.set(x, 2, -1, drum(Direction.Axis.Z));
        p.set(x, 1, 1, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
    }

    /** The post and arm they were lifting the second frame with, its chain still down over one of the frame's stones. */
    private static void derrick(ArrivalRoomPiece p) {
        p.set(-2, 1, 4, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        for (int y = 2; y <= 3; y++) p.set(-2, y, 4, b(Blocks.END_STONE_BRICK_WALL));
        p.set(-2, 4, 4, b(Blocks.PURPUR_BLOCK));
        p.set(-3, 4, 4, stair(Blocks.PURPUR_STAIRS, Direction.EAST, true));
        p.set(-1, 4, 4, stair(Blocks.PURPUR_STAIRS, Direction.WEST, true));
        for (int y = 2; y <= 3; y++) p.set(-3, y, 4, b(Blocks.CHAIN));
    }

    /** A frame stone on the cutting bench, not yet given its eye, and offcuts by it. */
    private static void cutting(ArrivalRoomPiece p, ArrivalRoomRuin.Plan plan) {
        in(p, plan, 5, 1, 3, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), true));
        in(p, plan, 5, 2, 3, ModBlocks.THRESHOLD_FRAME.get().defaultBlockState());
        in(p, plan, 5, 1, 4, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), true));
        in(p, plan, 3, 1, 5, b(ModCities.CRUMBLED_PURPUR.get()));
        in(p, plan, 4, 1, 5, slab(Blocks.PURPUR_SLAB, false));
    }

    // ---- the surveyors ----

    /** Where they wrote it down: a stone reading stand, its book gone, between two shelves. */
    private static void stand(ArrivalRoomPiece p, int side) {
        int x = side * BACK;
        p.set(x, 1, 0, b(ModGround.VOID_SLATE_BRICK_WALL.get()));
        p.set(x, 2, 0, stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), side < 0 ? Direction.WEST : Direction.EAST, false));
        for (int z = -1; z <= 1; z += 2) p.set(x, 1, z, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), true));
        p.set(x, 2, -1, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        p.urn(x, 2, 1);
        p.set(side * (BACK + 1), 3, 0, b(ModTearPond.PALE_FROGLIGHT.get()));
    }

    /** The marks they set out with, cut and never placed. */
    private static void shelves(ArrivalRoomPiece p, int side) {
        int x = side * BACK;
        for (int z = -1; z <= 1; z++) p.set(x, 1, z, z == 0 ? slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), true) : b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        p.set(x, 2, -1, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        p.set(x, 2, 1, slab(Blocks.END_STONE_BRICK_SLAB, false));
    }

    /**
     * The cluster laid out in the floor as it lies: the Eyrie in purpur in the middle, a carved stone for each satellite on its own side,
     * and a light under the one this room stands on.
     */
    private static void chart(ArrivalRoomPiece p) {
        ClusterLattice l = EndLattice.forSeed(p.seed);
        double e = l.settings().endScale();
        Satellite here = l.nearestSatellite(p.origin.getX() / e, p.origin.getZ() / e);
        Cluster c = l.cluster(here.cell());
        for (var m : marks(c, here).entrySet()) {
            int x = CHART_X + m.getKey().getX(), z = CHART_Z + m.getKey().getZ();
            p.set(x, 0, z, m.getValue());
            p.set(x, 1, z, b(Blocks.AIR)); // swept: no rubble on it, no chorus in it
        }
    }

    /** The chart's stones by their place on it, from its middle. */
    static Map<BlockPos, BlockState> marks(Cluster c, Satellite here) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (int x = -CHART_DX; x <= CHART_DX; x++)
            for (int z = -CHART_DZ; z <= CHART_DZ; z++) out.put(new BlockPos(x, 0, z), b(ModGround.VOID_SLATE_TILES.get()));
        double far = 1;
        for (Satellite s : c.satellites()) far = Math.max(far, Math.hypot(s.x() - c.centerX(), s.z() - c.centerZ()));
        out.put(BlockPos.ZERO, b(Blocks.PURPUR_BLOCK));
        for (Satellite s : c.satellites()) {
            // two that lie close together each have their own stone, side by side
            BlockPos at = mark(c, s, far);
            BlockPos free = out.entrySet().stream().filter(m -> m.getValue().is(ModGround.VOID_SLATE_TILES.get())).map(Map.Entry::getKey)
                    .min(Comparator.<BlockPos>comparingDouble(q -> q.distSqr(at)).thenComparing(Comparator.naturalOrder())).orElse(at);
            out.put(free, b(s.equals(here) ? ModTearPond.PALE_FROGLIGHT.get() : ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        }
        return out;
    }

    /** Where a satellite lies on the chart; never on the Eyrie. */
    private static BlockPos mark(Cluster c, Satellite s, double far) {
        double dx = (s.x() - c.centerX()) / far, dz = (s.z() - c.centerZ()) / far;
        int x = (int) Math.round(dx * CHART_DX), z = (int) Math.round(dz * CHART_DZ);
        if (x == 0 && z == 0) {
            if (Math.abs(dx) >= Math.abs(dz)) x = dx < 0 ? -1 : 1;
            else z = dz < 0 ? -1 : 1;
        }
        return new BlockPos(x, 0, z);
    }

    /** The staff they sighted by, on its foot, and the last two marks beside it. */
    private static void staff(ArrivalRoomPiece p, ArrivalRoomRuin.Plan plan) {
        in(p, plan, 5, 1, 3, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        for (int y = 2; y <= 3; y++) in(p, plan, 5, y, 3, b(Blocks.END_STONE_BRICK_WALL));
        in(p, plan, 5, 4, 3, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        in(p, plan, 3, 1, 5, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        in(p, plan, 4, 1, 5, slab(Blocks.END_STONE_BRICK_SLAB, false));
    }

    // ---- the ones who waited ----

    /** A light on the shelf for each party that had gone on; the last one was never stood up. */
    private static void vigil(ArrivalRoomPiece p, int side) {
        int x = side * BACK;
        for (int z = -1; z <= 1; z++) {
            p.set(x, 1, z, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), true));
            p.set(x, 2, z, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, z == 1 ? Direction.NORTH : Direction.UP));
        }
    }

    /** One of them, laid down where the First had a light: a plain lid, a carved stone at the head. */
    private static void grave(ArrivalRoomPiece p, int side) {
        int x = side * BACK;
        p.set(x, 1, -1, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        for (int z = 0; z <= 1; z++) p.set(x, 1, z, slab(Blocks.PURPUR_SLAB, false));
    }

    /** The packs along the wall by the door, each on its stone: stores, rope, and one stone whose pack was fetched. */
    private static void packs(ArrivalRoomPiece p, ArrivalRoomRuin.Plan plan) {
        int[][] places = {{5, 3}, {3, 5}, {5, 4}, {4, 5}};
        for (int i = 0; i < places.length; i++) {
            int x = places[i][0], z = places[i][1];
            if (!plan.inside(x, z)) continue;
            p.set(x, 1, z, slab(Blocks.END_STONE_BRICK_SLAB, true));
            switch (i) {
                case 0 -> p.urn(x, 2, z);
                case 1 -> p.set(x, 2, z, b(Blocks.CHAIN).setValue(ChainBlock.AXIS, Direction.Axis.X));
                case 2 -> p.set(x, 2, z, slab(Blocks.PURPUR_SLAB, false));
                default -> {}
            }
        }
    }

    // ---- helpers ----

    private static void in(ArrivalRoomPiece p, ArrivalRoomRuin.Plan plan, int x, int y, int z, BlockState s) {
        if (plan.inside(x, z)) p.set(x, y, z, s);
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState drum(Direction.Axis axis) {
        return b(Blocks.PURPUR_PILLAR).setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState slab(Block block, boolean top) {
        return b(block).setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState stair(Block block, Direction facing, boolean top) {
        return b(block).setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
}
