package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.HeartveinBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * What each platform of a Strayed Hall was while it was still one hall of the First (docs/23): the round one a place to sit
 * before going in, the ring the kerb of their well, the span the arches of the way between two rooms, the steps the seats
 * they heard one another from. All of it broken, and none of it before a door.
 */
final class StrayRooms {
    /** The front seats of the steps, and where a block of the broken arch lies: ground no door needs. */
    static final int[][] SEATS = {{4, 3}, {4, 4}, {-4, 3}, {-4, 4}};
    static final int[] FALLEN = {3, 4};

    private final ServerLevel level;
    private final BlockPos c;
    private final StrayLayout.Plan plan;
    private final int room;
    private final StraySkin skin;
    private final long seed;

    private StrayRooms(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, int room, StraySkin skin, long seed) {
        StrayLayout.Room r = plan.rooms().get(room);
        this.level = level;
        this.c = middle.offset(r.x(), r.y(), r.z());
        this.plan = plan;
        this.room = room;
        this.skin = skin;
        this.seed = seed;
    }

    /** After a platform's floor, pillars and walls stand, before what grew on it since. */
    static void furnish(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, int room, StraySkin skin, long seed) {
        StrayRooms f = new StrayRooms(level, middle, plan, room, skin, seed);
        if (room == plan.arena() - 1) f.stayed();
        switch (plan.rooms().get(room).kind()) {
            case ROUND -> f.benches();
            case RING -> f.well();
            case SPAN -> {
                f.arch(-5, false);
                f.arch(5, true);
            }
            case STEPS -> f.seats();
            default -> {}
        }
    }

    /** One of them was standing where the hall tore, and stayed: sculk now, at the edge, looking after the rest of it, with an urn beside. */
    private void stayed() {
        // where there is floor beside it for the urn, if there is such a place
        for (boolean any : new boolean[] {false, true})
            for (int[] e : StrayShell.edge(plan, room, seed)) {
                BlockPos urn = beside(e);
                if (urn == null && !any || !put(e[0], 1, e[1], Blocks.SCULK.defaultBlockState())) continue;
                put(e[0], 2, e[1], Blocks.SCULK.defaultBlockState());
                put(e[0], 3, e[1], Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
                for (int x = e[0] - 1; x <= e[0] + 1; x++)
                    for (int z = e[1] - 1; z <= e[1] + 1; z++) {
                        BlockPos floor = floor(x, z);
                        if (floor.above().equals(urn) || !paved(floor)) continue;
                        if (hash(x, 69, z) < 0.75) level.setBlock(floor, Blocks.SCULK.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                if (urn != null) StrayHallBuilder.urn(level, urn, seed, true);
                return;
            }
    }

    /** Free floor right beside a column, out of everyone's way, or null. */
    @Nullable
    private BlockPos beside(int[] e) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = e[0] + d.getStepX(), z = e[1] + d.getStepZ();
            BlockPos floor = floor(x, z);
            if (paved(floor) && !StrayDressing.kept(plan, room, x, z) && level.getBlockState(floor.above()).isAir()) return floor.above();
        }
        return null;
    }

    private BlockPos floor(int x, int z) {
        return c.offset(x, StrayHallBuilder.lie(plan.rooms().get(room), skin, x, z, seed), z);
    }

    private boolean paved(BlockPos floor) {
        return !level.getBlockState(floor).isAir() && !level.getBlockState(floor).is(skin.lamp().getBlock());
    }

    /**
     * What a side room was kept for, along its wall on {@code side}, each cave's hall its own: two troughs for tears to settle in, one still full with a lamp under it, one run dry; crystals cut from short to long; lamps nobody hung; a heart's vessels, laid up like logs; or the last of the dressed stone.
     */
    static void stock(ServerLevel level, BlockPos c, int side, StraySkin skin) {
        for (int z = 1; z <= 3; z++) {
            BlockPos floor = c.offset(3 * side, 0, z);
            List<BlockState> up = switch (skin) {
                case GROTTO -> List.of();
                case CRYSTAL -> z == 1 ? List.of(Blocks.CALCITE.defaultBlockState(), cluster()) : z == 2 ? List.of(Blocks.CALCITE.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState(), cluster())
                        : List.of(Blocks.CALCITE.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState(), cluster());
                case LANTERN -> z == 1 ? List.of(skin.lamp()) : z == 2 ? List.of(skin.accent(), skin.lamp()) : List.of(skin.accent(), ModGround.CHORUS_LOAM.get().defaultBlockState());
                case HEART -> z == 1 ? List.of(vessel()) : List.of(vessel(), vessel());
                case BREACH -> z == 1 ? List.of(slabOf(skin)) : z == 2 ? List.of(skin.pillar()) : List.of(skin.pillar(), skin.pillar());
            };
            if (skin == StraySkin.GROTTO && z != 2) {
                // let into the floor, with stone between them, or the full one would run into the dry one
                level.setBlock(floor, z == 3 ? Blocks.AIR.defaultBlockState() : ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(floor.below(), z == 3 ? skin.worn() : skin.lamp(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            for (int y = 0; y < up.size(); y++) level.setBlock(floor.above(y + 1), up.get(y), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static BlockState cluster() {
        return Blocks.AMETHYST_CLUSTER.defaultBlockState();
    }

    private static BlockState vessel() {
        return ModUnder.HEARTVEIN.get().defaultBlockState().setValue(HeartveinBlock.SPENT, true).setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
    }

    /** Seats built round the feet of the four pillars, the doors between them. */
    private void benches() {
        for (int[] p : StrayLayout.pillars(StrayLayout.Kind.ROUND)) {
            if (StrayShell.gone(plan, room, p[0], p[1], seed)) continue;
            int x = Integer.signum(p[0]), z = Integer.signum(p[1]);
            if (hash(x, 61, z) < 0.8) put(p[0] + x, 1, p[1], seat(x > 0 ? Direction.WEST : Direction.EAST));
            if (hash(x, 62, z) < 0.8) put(p[0], 1, p[1] + z, seat(z > 0 ? Direction.NORTH : Direction.SOUTH));
        }
    }

    /** The kerb of the well the hall was built round, broken down in places; the well went on to nowhere. */
    private void well() {
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = Math.hypot(x, z);
                if (d < 3.6 || d >= 4.7 || x == 0 || z == 0 || hash(x, 63, z) < 0.12) continue;
                put(x, 1, z, hash(x, 64, z) < 0.25 ? slab() : skin.pillar());
            }
    }

    /** An arch over an end of the neck; the far one has come down on one side. */
    private void arch(int z, boolean broken) {
        int down = hash(z, 65, 0) < 0.5 ? -1 : 1;
        for (int s = -1; s <= 1; s += 2) {
            boolean stump = broken && s == down;
            for (int y = 1; y <= (stump ? 2 : 4); y++) set(2 * s, y, z, skin.pillar());
            if (stump) {
                put(FALLEN[0] * s, 1, FALLEN[1], skin.accent());
                continue;
            }
            set(s, 4, z, seat(s < 0 ? Direction.WEST : Direction.EAST).setValue(StairBlock.HALF, Half.TOP));
            set(2 * s, 5, z, skin.accent());
            set(s, 5, z, skin.accent());
        }
        if (!broken) set(0, 5, z, skin.accent());
    }

    /** Seats in two tiers down both sides of the steps, facing whoever stood between them. */
    private void seats() {
        for (int[] at : SEATS) {
            Direction back = at[0] > 0 ? Direction.EAST : Direction.WEST;
            if (hash(at[0], 66, at[1]) < 0.85) put(at[0], 1, at[1], seat(back));
            int x = at[0] + Integer.signum(at[0]);
            if (hash(x, 67, at[1]) < 0.7 && put(x, 1, at[1], skin.pillar()) && hash(x, 68, at[1]) < 0.6) put(x, 2, at[1], seat(back));
        }
    }

    /** A stair of the hall's own stone. */
    private BlockState seat(Direction back) {
        Block b = switch (skin) {
            case GROTTO, BREACH, HEART -> ModGround.POLISHED_VOID_SLATE_STAIRS.get();
            case CRYSTAL, LANTERN -> Blocks.END_STONE_BRICK_STAIRS;
        };
        return b.defaultBlockState().setValue(StairBlock.FACING, back);
    }

    private BlockState slab() {
        return slabOf(skin);
    }

    private static BlockState slabOf(StraySkin skin) {
        Block b = switch (skin) {
            case GROTTO, BREACH, HEART -> ModGround.POLISHED_VOID_SLATE_SLAB.get();
            case CRYSTAL, LANTERN -> Blocks.END_STONE_BRICK_SLAB;
        };
        return b.defaultBlockState();
    }

    private double hash(int x, int y, int z) {
        return StrayHallBuilder.hash(seed, x, y, z);
    }

    /** A block on the floor, where there is bare floor for it and no door needs the ground. */
    private boolean put(int x, int y, int z, BlockState s) {
        int lie = StrayHallBuilder.lie(plan.rooms().get(room), skin, x, z, seed);
        BlockPos p = c.offset(x, lie + y, z), under = p.below();
        if (StrayDressing.kept(plan, room, x, z) || !level.getBlockState(p).isAir() || level.getBlockState(under).isAir() || level.getBlockState(under).is(skin.lamp().getBlock())) return false;
        level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return true;
    }

    private void set(int x, int y, int z, BlockState s) {
        level.setBlock(c.offset(x, StrayHallBuilder.lie(plan.rooms().get(room), skin, x, z, seed) + y, z), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
