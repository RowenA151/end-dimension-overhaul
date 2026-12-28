package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.compat.EndRemastered;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.StrongholdConfig;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Threshold Stronghold, built in code: a small stronghold in the classic stone-brick style. Layout (x across, z
 * inward from the stair, y up from the floor): a stair down from the surface (z 0–14), a corridor (z 15–20), the survey
 * library (z 21–31), the storeroom (z 31–37) and the portal room (z 37–49) whose 2×2 Threshold frame opening corner is
 * at ({@link #FRAME_X}, 1, {@link #FRAME_Z}). Stone bricks mossy and cracked in patches, cobwebs and roots, one of the
 * builders' End-stone murals over the frame. The pillagers' camp outside is {@link StrongholdCampPiece}.
 *
 * <p>Up to four rooms branch off the main line, as drawn: a guardroom west of the corridor, a cistern west of the library, a map room
 * east of it and a block of cells east of the storeroom. Pillagers have got in and hold the place (some of them
 * inside, kept in it).
 *
 * <p>That is a {@link StrongholdKind#CAMP}; three other {@link StrongholdKind}s share the plan. A sealed one nobody ever
 * found: sunk far below the surface with no way out (its stair caved in at the top), unlit, cracked, part-fallen and
 * infested. A hold is Vindicators': its doors broken in, its shelves torn out for barricades, its guardroom a barracks.
 * A study is an Evoker's: a stone body on chains in the cleared library, as the builders made their Keepers, and Allays
 * in the cells to shut up in it.
 *
 * <p>Which of the side rooms there are, and where, is a {@link StrongholdPlan}. Each is written here at one place and
 * built {@link #in} its own.
 */
public class ThresholdStrongholdPiece extends RuinBuild {
    public static final int DEPTH = 15;
    public static final int FRAME_X = 11, FRAME_Z = 42;
    /** The storeroom chest as drawn, holding the cluster's chart ({@link #chest}: where it stands). */
    private static final BlockPos CHEST = new BlockPos(8, 1, 35);
    /** The storeroom's spent Void Altar as drawn ({@link #altar}: where it stands). */
    private static final BlockPos ALTAR = new BlockPos(14, 1, 33);
    public static final ResourceKey<LootTable> CHEST_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/threshold_stronghold"));

    static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    static final BlockState MOSSY = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    static final BlockState CRACKED = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    static final BlockState CHISELED = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);

    /** A place somebody stands in: x, z on the floor (y 1), as drawn in that side room, or in the hall itself. */
    private record Post(@javax.annotation.Nullable StrongholdPlan.Room room, int x, int z) {}

    /** Where the camp's pillagers stand inside, in the order they're used (a room that isn't there is passed over). */
    private static final List<Post> CAMP_POSTS = List.of(new Post(null, 8, 24), new Post(StrongholdPlan.Room.MAP_ROOM, 28, 25),
            new Post(StrongholdPlan.Room.GUARDROOM, -4, 17), new Post(StrongholdPlan.Room.CELLS, 27, 34), new Post(null, 11, 34),
            new Post(null, 14, 29), new Post(StrongholdPlan.Room.CISTERN, -11, 23), new Post(null, 11, 17));
    /** The hold's Vindicators: in the barracks, behind the library's barricade, before the frame. */
    private static final List<Post> HOLD_POSTS = List.of(new Post(StrongholdPlan.Room.GUARDROOM, -4, 17), new Post(null, 7, 27),
            new Post(null, 14, 38), new Post(StrongholdPlan.Room.GUARDROOM, 1, 17), new Post(null, 11, 34));
    /** The study: the Evoker at its work, its guards at the library's door and by the cells. */
    private static final List<Post> EVOKER_POSTS = List.of(new Post(null, 11, 29), new Post(null, 14, 29));
    private static final List<Post> GUARD_POSTS = List.of(new Post(null, 7, 24), new Post(StrongholdPlan.Room.CELLS, 27, 34), new Post(null, 11, 34), new Post(null, 11, 17));
    /** The middle of the stronghold, where its own pillagers are kept to (piece-local). */
    public static final BlockPos KEEP = new BlockPos(11, 1, 28);
    /** The main hall's open spaces. */
    private static final List<BoundingBox> HALL = List.of(
            new BoundingBox(10, 1, -1, 12, 40, 14), // the stair and its shaft
            new BoundingBox(10, 1, 15, 12, 4, 21), // the corridor and its door into the library
            new BoundingBox(4, 1, 22, 18, 6, 30), // the survey library
            new BoundingBox(10, 1, 31, 12, 3, 31), new BoundingBox(10, 1, 37, 12, 3, 37), // doorways
            new BoundingBox(7, 1, 32, 15, 4, 36), // the storeroom
            new BoundingBox(5, 1, 38, 17, 8, 48)); // the portal room

    /** Extra height of the entrance shaft when the ground at the stair top is higher than the stair. */
    private final int shaft;
    private final StrongholdKind kind;
    /** The side rooms there are and where they stand. Saved: the config may change before every chunk is built. */
    private final List<StrongholdPlan.Placed> rooms;
    private final List<BoundingBox> interiors;
    /** The room this thread is building, drawn at one place and built at another (null: the hall, where it is drawn). Per thread, like the level. */
    private static final ThreadLocal<StrongholdPlan.Frame> FRAME = new ThreadLocal<>();

    public ThresholdStrongholdPiece(BlockPos origin, long seed, int shaft, StrongholdKind kind) {
        this(origin, seed, shaft, kind, StrongholdPlan.of(seed ^ origin.asLong() * 0x9E3779B97F4A7C15L, kind, StrongholdConfig.roomChance(), StrongholdConfig.roomsLeast()));
    }

    /** One with these side rooms (tests build each plan they want). */
    public ThresholdStrongholdPiece(BlockPos origin, long seed, int shaft, StrongholdKind kind, List<StrongholdPlan.Placed> rooms) {
        super(ModStructures.THRESHOLD_STRONGHOLD_PIECE.get(), origin, seed,
                new BoundingBox(origin.getX() - 15, origin.getY() - 4, origin.getZ() - 4, origin.getX() + 37, origin.getY() + DEPTH + 1 + shaft, origin.getZ() + 50));
        this.shaft = shaft;
        this.kind = kind;
        this.rooms = rooms;
        this.interiors = interiorsOf(rooms);
    }

    public ThresholdStrongholdPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.THRESHOLD_STRONGHOLD_PIECE.get(), tag);
        this.shaft = tag.getInt("shaft");
        this.kind = StrongholdKind.of(tag.getString("kind"));
        this.rooms = StrongholdPlan.load(tag.getIntArray("rooms"));
        this.interiors = interiorsOf(rooms);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("shaft", shaft);
        tag.putString("kind", kind.id());
        tag.putIntArray("rooms", StrongholdPlan.save(rooms));
    }

    public StrongholdKind kind() {
        return kind;
    }

    public List<StrongholdPlan.Placed> rooms() {
        return rooms;
    }

    /** The chart's chest (piece-local). */
    public BlockPos chest() {
        return stored(CHEST);
    }

    /** The spent Void Altar (piece-local). */
    public BlockPos altar() {
        return stored(ALTAR);
    }

    /** The storeroom's stores stand along the side its passage doesn't open to. */
    private BlockPos stored(BlockPos drawn) {
        return storesEast() ? new BlockPos(StrongholdPlan.MIRROR.x(drawn.getX()), drawn.getY(), drawn.getZ()) : drawn;
    }

    private boolean storesEast() {
        return rooms.stream().anyMatch(p -> p.slot() == StrongholdPlan.Slot.STOREROOM && !p.east());
    }

    /** How many Vindicators, Pillagers and Evokers live inside (the camp has its own). */
    public int garrison() {
        return switch (kind) {
            case CAMP -> Math.min(standing(CAMP_POSTS), EndOverhaulConfig.strongholdInsidePillagers());
            case SEALED -> 0;
            case HOLD -> Math.min(standing(HOLD_POSTS), StrongholdConfig.holdVindicators(rand(720)));
            case STUDY -> Math.min(standing(EVOKER_POSTS), StrongholdConfig.studyEvokers()) + Math.min(standing(GUARD_POSTS), StrongholdConfig.studyVindicators());
        };
    }

    private int standing(List<Post> posts) {
        return (int) posts.stream().filter(p -> p.room == null || placed(p.room) != null).count();
    }

    @javax.annotation.Nullable
    private StrongholdPlan.Placed placed(StrongholdPlan.Room room) {
        for (StrongholdPlan.Placed p : rooms) if (p.room() == room) return p;
        return null;
    }

    private static List<BoundingBox> interiorsOf(List<StrongholdPlan.Placed> rooms) {
        List<BoundingBox> all = new ArrayList<>(HALL);
        for (StrongholdPlan.Placed p : rooms) {
            int[] w = p.walls(), way = p.passage();
            all.add(new BoundingBox(w[0] + 1, w[1] + 1, w[2] + 1, w[3] - 1, w[4] - 1, w[5] - 1));
            all.add(new BoundingBox(way[0], 1, p.door(), way[1], 3, p.door()));
        }
        return List.copyOf(all);
    }

    /** Runs {@code build} with everything it draws moved to {@code frame}'s place. */
    private void in(@javax.annotation.Nullable StrongholdPlan.Frame frame, Runnable build) {
        StrongholdPlan.Frame outer = FRAME.get();
        FRAME.set(frame);
        try {
            build.run();
        } finally {
            if (outer == null) FRAME.remove();
            else FRAME.set(outer);
        }
    }

    @Override
    protected BlockPos at(int x, int y, int z) {
        StrongholdPlan.Frame f = FRAME.get();
        return f == null ? super.at(x, y, z) : super.at(f.x(x), y, f.z(z));
    }

    @Override
    protected void set(int x, int y, int z, BlockState state) {
        StrongholdPlan.Frame f = FRAME.get();
        if (f != null) {
            if (!inClip(x, y, z)) return;
            if (f.mirrored()) state = state.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK);
            if (f.turned()) state = state.mirror(net.minecraft.world.level.block.Mirror.LEFT_RIGHT);
        }
        super.set(x, y, z, state);
    }

    @Override
    protected List<BoundingBox> interiors() {
        return interiors;
    }

    // ---- the stronghold's palette: stone bricks, worn ----

    @Override
    protected BlockState wall(int x, int y, int z) {
        double r = patch(x, y, z, 11);
        if (sealed()) {
            // Far gone: mostly cracked, crumbled to cobble in patches, and silverfish in the walls.
            if (roll(x, y, z, 77) < 0.04) return Blocks.INFESTED_CRACKED_STONE_BRICKS.defaultBlockState();
            if (r < 0.08) return MOSSY;
            if (r < 0.42) return CRACKED;
            if (r < 0.52) return origin.getY() + y < 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            return STONE_BRICKS;
        }
        if (r < 0.16) return MOSSY;
        if (r < 0.28) return CRACKED;
        return STONE_BRICKS;
    }

    @Override
    protected BlockState rubbleSlab() {
        return slab(Blocks.STONE_BRICK_SLAB, false);
    }

    @Override
    protected net.minecraft.world.level.block.Block trimStairs() {
        return Blocks.STONE_BRICK_STAIRS;
    }

    @Override
    protected net.minecraft.world.level.block.Block capitalStairs() {
        return Blocks.POLISHED_ANDESITE_STAIRS;
    }

    @Override
    protected net.minecraft.world.level.block.Block plinthSlab() {
        return Blocks.STONE_BRICK_SLAB;
    }

    /** Trim (floor borders, lintels): polished andesite, mossy bricks where the damp got in. */
    @Override
    protected BlockState purpur(int x, int y, int z) {
        return patch(x, y, z, 13) < 0.25 ? MOSSY : Blocks.POLISHED_ANDESITE.defaultBlockState();
    }

    /** Columns: bricks banded with chiseled courses. */
    @Override
    protected BlockState pillar(int x, int y, int z) {
        if (Math.floorMod(y, 3) == 0) return CHISELED;
        return patch(x, y, z, 14) < 0.25 ? MOSSY : STONE_BRICKS;
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        encase(9, 0, 15, 13, 5, 21);
        encase(3, 0, 21, 19, 7, 31);
        encase(6, 0, 31, 16, 5, 37);
        encase(4, -1, 37, 18, 9, 49);
        for (StrongholdPlan.Placed p : rooms) {
            int[] w = p.walls(), way = p.passage();
            int mural = p.room() == StrongholdPlan.Room.MAP_ROOM ? 1 : 0; // set back into the rock behind the far wall
            encase(w[0] - (p.east() ? 0 : mural), w[1], w[2], w[3] + (p.east() ? mural : 0), w[4], w[5]);
            encase(way[0], 0, p.door() - 1, way[1], 4, p.door() + 1);
        }
        // The offshoots first: the main rooms' walls then stand over their passages' ends, and the openings are cut last.
        for (StrongholdPlan.Placed p : rooms) shell(p.passage()[0], 0, p.door() - 1, p.passage()[1], 4, p.door() + 1);
        for (StrongholdPlan.Placed p : rooms)
            in(p, switch (p.room()) {
                case GUARDROOM -> this::guardroom;
                case CISTERN -> this::cistern;
                case MAP_ROOM -> this::mapRoom;
                case CELLS -> this::cells;
            });
        stair();
        corridor();
        library();
        in(storesEast() ? StrongholdPlan.MIRROR : null, this::storeroom);
        portalRoom();
        for (StrongholdPlan.Placed p : rooms) {
            int[] way = p.passage();
            // The library's shelves stand a block out from its walls: a passage goes through them too.
            int out = p.slot() == StrongholdPlan.Slot.LIBRARY ? 1 : 0;
            fill(way[0] - (p.east() ? out : 0), 1, p.door(), way[1] + (p.east() ? 0 : out), 3, p.door(), AIR);
        }
        if (kind == StrongholdKind.HOLD) barricades();
        if (sealed()) decay();
        else garrisoned();
    }

    /** Sunk deep and long abandoned: nobody ever reached it. */
    private boolean sealed() {
        return kind == StrongholdKind.SEALED;
    }

    /** Cobweb density: thick where nobody has been. */
    private double webs() {
        return sealed() ? 2.5 : 1;
    }

    /** A light the pillagers keep going; none in a sealed stronghold, and its lanterns have mostly come down. */
    private void lit(int x, int y, int z, BlockState s) {
        if (!sealed() || (s.is(Blocks.LANTERN) && roll(x, y, z, 79) < 0.25)) set(x, y, z, s);
    }

    private BlockState torch(Direction facing) {
        return Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, facing);
    }

    private void lantern(int x, int y, int z) {
        lit(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** A doorway in a wall across z: the opening and a stone-brick arch round it. */
    private void doorway(int z) {
        fill(10, 1, z, 12, 3, z, AIR);
        for (int y = 1; y <= 3; y++) {
            set(9, y, z, pillar(9, y, z));
            set(13, y, z, pillar(13, y, z));
        }
        set(10, 3, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
        set(12, 3, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
        for (int x = 9; x <= 13; x++) set(x, 4, z, CHISELED);
    }

    // ---- the way in ----

    private void stair() {
        for (int z = 0; z <= 14; z++) {
            int f = Math.max(0, 14 - z);
            for (int x = 9; x <= 13; x++)
                for (int y = Math.max(0, f - 1); y <= f + 5; y++) set(x, y, z, wall(x, y, z));
            fill(10, f + 1, z, 12, f + 4, z, AIR);
            for (int x = 10; x <= 12; x++) {
                boolean worn = x == 11 && f > 0 && roll(x, f, z, 41) < 0.3;
                set(x, f, z, f > 0 ? (worn ? slab(Blocks.STONE_BRICK_SLAB, true) : stair(roll(x, f, z, 42) < 0.25 ? Blocks.MOSSY_STONE_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false)) : wall(x, f, z));
            }
            if (z % 4 == 1) {
                for (int y = f + 1; y <= f + 4; y++) {
                    set(9, y, z, pillar(9, y, z));
                    set(13, y, z, pillar(13, y, z));
                }
                set(10, f + 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
                set(12, f + 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
            } else if (z % 4 == 3 && z > 2) lit(10, f + 3, z, torch(Direction.EAST));
        }
        if (sealed()) {
            // Never dug out: the top of the stair has fallen in and the mouth is rock.
            for (int x = 9; x <= 13; x++)
                for (int y = DEPTH - 2; y <= DEPTH + 5; y++) set(x, y, -1, rock(x, y, -1));
            for (int z = 0; z <= 3; z++) {
                int f = 14 - z;
                for (int x = 10; x <= 12; x++)
                    for (int y = f + 1; y <= f + 4; y++) if (roll(x, y, z, 83) < 0.9 - z * 0.15) set(x, y, z, debris(x, y, z));
            }
            return;
        }
        fill(10, DEPTH, 0, 12, DEPTH + 4, 1, AIR); // no roof over the mouth, whatever the ground does
        // The highest ground over the mouth (the same answer from every chunk the shaft touches: neighbours are readable).
        int ground = Integer.MIN_VALUE;
        for (int x = 10; x <= 12; x++)
            for (int z = 0; z <= 1; z++) {
                BlockPos c = at(x, 0, z);
                ground = Math.max(ground, level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, c.getX(), c.getZ()) - origin.getY());
            }
        int top = Math.max(DEPTH + 1 + shaft, ground);
        if (top > DEPTH + 1) {
            for (int x = 9; x <= 13; x++)
                for (int y = DEPTH; y <= top; y++)
                    for (int z = -1; z <= 2; z++) {
                        // the shaft's front wall stands over the stair, with the stair's own headroom under it: else nobody gets down
                        boolean head = z == 2 && y <= DEPTH + 1 && x > 9 && x < 13;
                        if (!head) set(x, y, z, wall(x, y, z));
                    }
            fill(10, DEPTH, 0, 12, top, 1, AIR);
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
            for (int y = DEPTH + 1; y <= top; y++) set(11, y, 0, ladder);
        }
        portico(top);
    }

    /**
     * The stair's mouth on the surface: the stub of a gatehouse the pillagers dug out. Four columns round the mouth,
     * broken at different heights, a lintel across the front pair only when both still reach it, a path of old slabs.
     */
    private void portico(int stairTop) {
        int[][] cols = {{8, -3}, {14, -3}, {8, 3}, {14, 3}};
        int[] height = new int[4];
        for (int i = 0; i < 4; i++) {
            int x = cols[i][0], z = cols[i][1];
            int g = groundAt(x, z);
            if (g < stairTop - 6 || g > stairTop + 6) {
                height[i] = -1;
                continue;
            }
            height[i] = 2 + (int) (rand(300 + i) * 4);
            foundation(x, g - 1, z, STONE_BRICKS, 8);
            set(x, g, z, CHISELED);
            for (int y = g + 1; y < g + height[i]; y++) set(x, y, z, pillar(x, y, z));
            set(x, g + height[i], z, rand(310 + i) < 0.5 ? slab(Blocks.MOSSY_STONE_BRICK_SLAB, false) : Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
        }
        int gl = groundAt(8, -3), gr = groundAt(14, -3);
        if (height[0] >= 5 && height[1] >= 5 && gl == gr) {
            int y = gl + 5;
            for (int x = 8; x <= 14; x++) set(x, y, -3, x == 8 || x == 14 ? CHISELED : stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, x % 2 == 0));
        } else {
            for (int i = 0; i < 6; i++) {
                int x = 7 + (int) (rand(330 + i) * 9), z = -4 - (int) (rand(340 + i) * 3);
                int g = groundAt(x, z);
                if (Math.abs(g - stairTop) > 4) continue;
                set(x, g, z, i % 3 == 0 ? CRACKED : i % 3 == 1 ? stair(Blocks.STONE_BRICK_STAIRS, Direction.from2DDataValue(i), false)
                        : slab(Blocks.STONE_BRICK_SLAB, false));
            }
        }
        for (int z = -1; z >= -4; z--)
            for (int x = 10; x <= 12; x++) {
                if (roll(x, 0, z, 45) < 0.3) continue;
                int g = groundAt(x, z);
                if (Math.abs(g - stairTop) > 2) continue;
                set(x, g - 1, z, roll(x, 1, z, 46) < 0.35 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : wall(x, g - 1, z));
                if (level().getBlockState(at(x, g, z)).canBeReplaced()) set(x, g, z, Blocks.AIR.defaultBlockState());
            }
    }

    private int groundAt(int x, int z) {
        BlockPos p = at(x, 0, z);
        return level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()) - origin.getY();
    }

    // ---- the corridor ----

    private void corridor() {
        for (int z = 15; z <= 20; z++)
            for (int x = 9; x <= 13; x++)
                for (int y = 0; y <= 5; y++) {
                    boolean edge = x == 9 || x == 13 || y == 0 || y == 5;
                    set(x, y, z, edge ? wall(x, y, z) : AIR);
                }
        for (int z = 15; z <= 20; z++) {
            set(10, 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
            set(12, 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
            // a strip of smooth stone down the middle of the floor, worn
            if (roll(11, 0, z, 47) > 0.2) set(11, 0, z, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        // Iron-barred windows into the rock either side, and torches between them.
        for (int x : new int[] {9, 13}) {
            set(x, 2, 17, Blocks.IRON_BARS.defaultBlockState());
            set(x, 3, 17, Blocks.IRON_BARS.defaultBlockState());
        }
        lit(10, 3, 19, torch(Direction.EAST));
        lit(12, 3, 15, torch(Direction.WEST));
        cobwebs(10, 15, 12, 20, 4, 0.08 * webs());
        doorway(21);
    }

    // ---- the Vindicators' work ----

    /** Doors hacked off their hinges, and what they put up against whoever comes down the stair next: never right across a room. */
    private void barricades() {
        for (int z : new int[] {21, 31, 37}) {
            BlockState leaf = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH)
                    .setValue(net.minecraft.world.level.block.DoorBlock.HINGE, net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT)
                    .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true);
            set(10, 1, z, leaf);
            set(10, 2, z, leaf.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            // the other leaf lies where it fell
            set(12, 1, z + 1, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        }
        // The corridor: one on the left, one on the right, so nobody comes down it at a run.
        heap(12, 15, 2);
        heap(10, 19, 2);
        heap(11, 19, 1);
        for (int x : new int[] {7, 8, 9, 13, 14, 15}) heap(x, 24, roll(x, 1, 24, 91) < 0.6 ? 2 : 1);
        for (int x : new int[] {8, 9, 15}) heap(x, 38, 1);
    }

    /** One column of a barricade: a shelf, a plank or a barrel stave wall, with a fence or a sill on top when it is two high. */
    private void heap(int x, int z, int high) {
        double r = roll(x, 0, z, 92);
        set(x, 1, z, r < 0.35 ? Blocks.BOOKSHELF.defaultBlockState() : r < 0.75 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        if (high > 1) set(x, 2, z, r < 0.5 ? Blocks.SPRUCE_FENCE.defaultBlockState() : Blocks.SPRUCE_SLAB.defaultBlockState());
    }

    // ---- the Evoker's work ----

    /**
     * The library cleared for it: a body of the builders' End stone on a block, as they made their Keepers, hung by its
     * arms from the ceiling with nothing in it yet, and candles round it on a ring of darker stone.
     */
    private void study() {
        for (int x = 7; x <= 15; x++)
            for (int z = 22; z <= 30; z++) {
                double d = Math.hypot(x - 11, z - 26);
                if (d > 2.6 && d < 3.7) set(x, 0, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        set(11, 0, 26, CHISELED);
        set(11, 1, 26, Blocks.SMOOTH_STONE.defaultBlockState());
        set(11, 2, 26, BRICKS);
        set(11, 3, 26, BRICKS);
        set(11, 4, 26, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        for (int x : new int[] {10, 12}) {
            set(x, 3, 26, stair(Blocks.END_STONE_BRICK_STAIRS, x == 10 ? Direction.EAST : Direction.WEST, true));
            set(x, 2, 26, Blocks.END_STONE_BRICK_WALL.defaultBlockState()); // its hands
            fill(x, 4, 26, x, 6, 26, CHAIN);
        }
        for (int[] c : new int[][] {{8, 25, 3}, {8, 27, 4}, {14, 25, 4}, {14, 27, 2}, {9, 28, 3}, {13, 28, 3}, {9, 24, 2}, {13, 24, 4}})
            set(c[0], 1, c[1], candles(c[2]));
        // What he needs by him: his notes' shelf, a brewing stand, a cauldron.
        set(17, 1, 29, Blocks.CAULDRON.defaultBlockState());
        set(5, 1, 29, Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(5, 2, 29, Blocks.BREWING_STAND.defaultBlockState());
    }

    // ---- the survey library: where the builders kept their charts ----

    private void library() {
        shell(3, 0, 21, 19, 7, 31);
        for (int x = 4; x <= 18; x++)
            for (int z = 22; z <= 30; z++) {
                BlockState s = (x == 4 || x == 18 || z == 22 || z == 30) ? purpur(x, 0, z) : ((x + z) % 2 == 0 ? STONE_BRICKS : wall(x, 0, z));
                set(x, 0, z, s);
            }
        doorway(21);
        doorway(31);
        // Shelves along both side walls, two high, broken up by columns; a gallery of slabs over them.
        for (int z = 23; z <= 29; z++)
            for (int x : new int[] {4, 18}) {
                if (z == 26) {
                    for (int y = 1; y <= 6; y++) set(x, y, z, pillar(x, y, z));
                    continue;
                }
                for (int y = 1; y <= 3; y++) {
                    double r = roll(x, y, z, 61), gone = sealed() ? 0.3 : kind == StrongholdKind.HOLD ? 0.6 : 0.12, webbed = sealed() ? 0.45 : gone + 0.08;
                    set(x, y, z, r < gone ? AIR : r < webbed ? Blocks.COBWEB.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
                }
                set(x + (x == 4 ? 1 : -1), 4, z, slab(Blocks.STONE_BRICK_SLAB, true));
            }
        if (kind == StrongholdKind.STUDY) study();
        else readingTable();
        for (int[] c : new int[][] {{7, 23}, {15, 23}, {7, 29}, {15, 29}}) {
            fill(c[0], 6, c[1], c[0], 6, c[1], CHAIN);
            // The Evoker works by candles and a colder light.
            if (kind == StrongholdKind.STUDY) set(c[0], 5, c[1], Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            else lantern(c[0], 5, c[1]);
        }
        corbels(4, 22, 18, 30, 6);
        cobwebs(5, 23, 17, 29, 6, 0.08 * webs());
        if (!sealed()) {
            roots(5, 23, 17, 29, 6, 0.04);
            // Whoever holds it has hung their banner over the way in.
            illagerBanner(7, 4, 22, Direction.SOUTH);
        }
    }

    private void readingTable() {
        // The middle: a long reading table of planks, candles burnt down on it, the pillagers' interest; a chandelier over it.
        for (int x = 9; x <= 13; x++) set(x, 1, 26, Blocks.SPRUCE_SLAB.defaultBlockState()
                .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        set(11, 2, 26, candles(3));
        set(9, 1, 25, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
        set(13, 1, 27, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
        fill(11, 5, 26, 11, 6, 26, CHAIN);
        lantern(11, 4, 26);
    }

    // ---- the storeroom ----

    private void storeroom() {
        shell(6, 0, 31, 16, 5, 37);
        doorway(31);
        doorway(37);
        for (int x = 7; x <= 15; x++)
            for (int z = 32; z <= 36; z++) set(x, 0, z, (x == 7 || x == 15 || z == 32 || z == 36) ? purpur(x, 0, z) : STONE_BRICKS);
        if (inClip(CHEST.getX(), CHEST.getY(), CHEST.getZ())) {
            set(CHEST.getX(), CHEST.getY(), CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ origin.asLong()), at(CHEST.getX(), CHEST.getY(), CHEST.getZ()), CHEST_LOOT);
        }
        ResourceKey<LootTable> stores = kind == StrongholdKind.STUDY ? io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdStudy()
                : io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdSupplies();
        barrel(8, 1, 33, stores);
        barrel(8, 2, 33, stores);
        barrel(8, 1, 34, stores);
        barrel(14, 1, 36, stores);
        set(15, 1, 32, Blocks.COBWEB.defaultBlockState());
        lit(8, 3, 32, torch(Direction.SOUTH));
        lit(14, 3, 36, torch(Direction.NORTH));
        cobwebs(7, 32, 15, 36, 4, 0.1 * webs());
        if (inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()) && rand(200) < EndOverhaulConfig.ruinOverchargeAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level(), at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), true);
    }

    // ---- the portal room ----

    private void portalRoom() {
        shell(4, 0, 37, 18, 9, 49);
        doorway(37);
        for (int x = 5; x <= 17; x++)
            for (int z = 38; z <= 48; z++) set(x, 0, z, (x == 5 || x == 17 || z == 38 || z == 48) ? purpur(x, 0, z) : wall(x, 0, z));
        // Lava pools either side of the frame, sunk into the floor and railed off, as in the old strongholds.
        for (int[] p : new int[][] {{6, 7}, {16, 17}}) {
            for (int x = p[0]; x <= p[1]; x++)
                for (int z = 40; z <= 45; z++) {
                    set(x, -1, z, wall(x, -1, z));
                    set(x, 0, z, Blocks.LAVA.defaultBlockState());
                }
            int rail = p[0] == 6 ? 8 : 15;
            for (int z = 40; z <= 45; z++) set(rail, 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            for (int x = p[0]; x <= p[1]; x++) {
                set(x, 1, 39, Blocks.STONE_BRICK_WALL.defaultBlockState());
                set(x, 1, 46, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        // The dais: a ring of slabs round the frame, steps up on the side you come in by.
        for (int x = 10; x <= 13; x++) {
            set(x, 1, 40, slab(Blocks.STONE_BRICK_SLAB, false));
            set(x, 1, 45, slab(Blocks.STONE_BRICK_SLAB, false));
        }
        for (int z = 41; z <= 44; z++) {
            set(9, 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
            set(14, 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
        }
        set(11, 1, 39, stair(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false));
        set(12, 1, 39, stair(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false));
        BlockPos corner = new BlockPos(FRAME_X, 1, FRAME_Z);
        List<BlockPos> ring = ThresholdFrameBlock.ring(corner);
        // With End Remastered: random eyes of its in every socket but one (or as many as the config says), each a different one.
        boolean others = EndRemastered.active();
        int sockets = 2 + (int) (rand(1) * 3);
        if (others) sockets = Math.min(sockets, EndRemastered.kinds());
        List<Integer> sides = new ArrayList<>(List.of(0, 2, 4, 6));
        for (int i = sides.size() - 1; i > 0; i--) {
            int j = (int) (rand(100 + i) * (i + 1));
            Integer t = sides.get(i);
            sides.set(i, sides.get(j));
            sides.set(j, t);
        }
        List<Integer> chosen = sides.subList(0, sockets);
        int prefilled = Math.max(0, sockets - (others ? io.github.rowena151.endoverhaul.config.EndOverhaulConfig.strongholdEndRemasteredEmpty() : 2));
        List<net.minecraft.world.item.Item> eyes = EndRemastered.pick(prefilled, seed ^ origin.asLong());
        BlockState frame = ModBlocks.THRESHOLD_FRAME.get().defaultBlockState();
        for (int i = 0; i < ring.size(); i++) {
            BlockPos r = ring.get(i);
            int idx = chosen.indexOf(i);
            BlockState block = frame.setValue(ThresholdFrameBlock.SOCKET, idx >= 0);
            if (idx >= 0 && idx < prefilled) frameEye(r.getX(), r.getY(), r.getZ(), block, idx < eyes.size() ? eyes.get(idx) : null);
            else set(r.getX(), r.getY(), r.getZ(), block);
        }
        for (BlockPos o : ThresholdFrameBlock.opening(corner)) set(o.getX(), 0, o.getZ(), Blocks.OBSIDIAN.defaultBlockState());
        // Columns at the corners, the builders' End-stone mural over the far wall, iron-barred windows.
        for (int[] c : new int[][] {{5, 38}, {17, 38}, {5, 48}, {17, 48}})
            for (int y = 1; y <= 8; y++) set(c[0], y, c[1], pillar(c[0], y, c[1]));
        mural(14, 7, 49, Direction.SOUTH, 0, 7, 5); // the Eye, whole: what the frame below wants
        corbels(5, 38, 17, 48, 8);
        for (int z : new int[] {41, 44}) {
            set(4, 4, z, Blocks.IRON_BARS.defaultBlockState());
            set(18, 4, z, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int[] t : new int[][] {{5, 42, 0}, {17, 43, 1}, {6, 48, 2}, {16, 48, 2}}) {
            Direction d = t[2] == 0 ? Direction.EAST : t[2] == 1 ? Direction.WEST : Direction.NORTH;
            lit(t[0], 4, t[1], torch(d));
        }
        fill(11, 8, 46, 11, 8, 46, CHAIN);
        lantern(11, 7, 46);
        // The silverfish nest under the stair, as in any stronghold's portal room.
        if (EndOverhaulConfig.strongholdSilverfishSpawner() && inClip(16, 1, 47)) {
            set(16, 1, 47, Blocks.SPAWNER.defaultBlockState());
            if (level().getBlockEntity(at(16, 1, 47)) instanceof SpawnerBlockEntity sp)
                sp.setEntityId(EntityType.SILVERFISH, RandomSource.create(seed));
        }
        cobwebs(6, 39, 16, 47, 8, 0.05 * webs());
    }

    // ---- the offshoots ----

    /** A floor of the build's stone inside a room's walls, bordered with trim. */
    private void floor(int x0, int z0, int x1, int z1, int y) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) set(x, y, z, (x == x0 || x == x1 || z == z0 || z == z1) ? purpur(x, y, z) : wall(x, y, z));
    }

    /** The guardroom, west of the corridor: bunks, a table, the guards' stores. */
    private void guardroom() {
        shell(-9, 0, 12, 3, 6, 20);
        floor(-8, 13, 2, 19, 0);
        for (int x : new int[] {-7, -4, -1}) {
            if (sealed() && roll(x, 1, 13, 85) < 0.7) { // the bedding long rotted away
                set(x, 1, 13, Blocks.BROWN_CARPET.defaultBlockState());
                continue;
            }
            BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.NORTH);
            set(x, 1, 13, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
            set(x, 1, 14, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        }
        for (int x = -5; x <= -3; x++) set(x, 1, 16, Blocks.SPRUCE_SLAB.defaultBlockState()
                .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        set(-6, 1, 16, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.WEST));
        set(-2, 1, 16, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.EAST));
        fill(-4, 5, 16, -4, 5, 16, CHAIN);
        lantern(-4, 4, 16);
        barrel(-7, 1, 19, io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdGuardroom());
        barrel(-6, 1, 19, io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdGuardroom());
        barrel(-7, 2, 19, io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdGuardroom());
        set(-3, 1, 19, Blocks.SMITHING_TABLE.defaultBlockState());
        if (!sealed()) {
            set(0, 1, 19, (kind == StrongholdKind.HOLD ? Blocks.GRINDSTONE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR) : Blocks.FLETCHING_TABLE.defaultBlockState()));
            if (kind == StrongholdKind.HOLD) barracks();
            illagerBanner(-1, 3, 19, Direction.NORTH);
        }
        lit(2, 3, 14, torch(Direction.WEST));
        lit(2, 3, 18, torch(Direction.WEST));
        lit(-8, 3, 16, torch(Direction.EAST));
        corbels(-8, 13, 2, 19, 5);
        cobwebs(-7, 14, 1, 18, 5, 0.06 * webs());
    }

    /** What the Vindicators added to the guardroom: bedrolls for those without a bunk, and a dummy to swing at. */
    private void barracks() {
        for (int[] b : new int[][] {{-8, 17}, {-5, 18}, {-2, 18}}) {
            set(b[0], 1, b[1], Blocks.GRAY_CARPET.defaultBlockState());
            set(b[0], 1, b[1] + 1, b[0] == -8 ? Blocks.GRAY_CARPET.defaultBlockState() : Blocks.WHITE_CARPET.defaultBlockState());
        }
        set(2, 1, 19, Blocks.SPRUCE_FENCE.defaultBlockState());
        set(2, 2, 19, Blocks.HAY_BLOCK.defaultBlockState());
        set(2, 3, 19, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(net.minecraft.world.level.block.CarvedPumpkinBlock.FACING, Direction.NORTH));
        set(-8, 1, 13, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
    }

    /** The cistern, west of the library: a sunken pool round a column, a walk of stone round it. Dry and full of bones when sealed. */
    private void cistern() {
        shell(-13, -3, 21, -1, 6, 31);
        for (int x = -12; x <= -2; x++)
            for (int z = 22; z <= 30; z++) {
                set(x, -2, z, wall(x, -2, z));
                set(x, -1, z, wall(x, -1, z));
            }
        floor(-12, 22, -2, 30, 0);
        for (int x = -9; x <= -5; x++)
            for (int z = 24; z <= 28; z++) {
                if (sealed()) {
                    set(x, -1, z, roll(x, -1, z, 87) < 0.2 ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
                    set(x, 0, z, roll(x, 0, z, 88) < 0.15 ? Blocks.COBWEB.defaultBlockState() : AIR);
                } else {
                    set(x, -1, z, Blocks.WATER.defaultBlockState());
                    set(x, 0, z, Blocks.WATER.defaultBlockState());
                }
            }
        // A low rim round the pool, a gap on the near side; the column in the middle holds the roof up.
        for (int x = -10; x <= -4; x++)
            for (int z = 23; z <= 29; z++) {
                boolean rim = x == -10 || x == -4 || z == 23 || z == 29;
                if (rim && !(x == -7 && z == 29)) set(x, 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        for (int y = -1; y <= 5; y++) set(-7, y, 26, pillar(-7, y, 26));
        for (int[] c : new int[][] {{-11, 23}, {-3, 23}, {-11, 29}, {-3, 29}}) {
            fill(c[0], 5, c[1], c[0], 5, c[1], CHAIN);
            lantern(c[0], 4, c[1]);
        }
        corbels(-12, 22, -2, 30, 5);
        cobwebs(-11, 23, -3, 29, 5, 0.06 * webs());
        if (!sealed()) roots(-11, 23, -3, 29, 5, 0.05);
    }

    /** The map room, east of the library: the builders' compass in the floor, a mural of the cluster; the pillagers' charts. */
    private void mapRoom() {
        shell(23, 0, 21, 33, 6, 31);
        floor(24, 22, 32, 30, 0);
        for (int x = 26; x <= 30; x++) set(x, 0, 26, Blocks.POLISHED_ANDESITE.defaultBlockState());
        for (int z = 24; z <= 28; z++) set(28, 0, z, Blocks.POLISHED_ANDESITE.defaultBlockState());
        set(28, 0, 26, CHISELED);
        mural(33, 5, 24, Direction.EAST, 2, 5, 3);
        for (int x = 26; x <= 30; x++) set(x, 1, 29, Blocks.SPRUCE_SLAB.defaultBlockState()
                .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        // A writing stand and its chair. When sealed they are aside from where the map room's ceiling came down ({@link #decay}).
        int stand = sealed() ? 25 : 28;
        set(stand, 1, 23, Blocks.SPRUCE_FENCE.defaultBlockState());
        set(stand, 2, 23, Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
        set(stand, 1, 22, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
        fill(28, 5, 26, 28, 5, 26, CHAIN);
        lantern(28, 4, 26);
        if (!sealed()) {
            set(25, 1, 22, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
            set(31, 1, 22, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        }
        // The survey's own barrels: paper and maps, now and then a compass or a spyglass (sealed ones too).
        for (int x : new int[] {24, 32}) barrel(x, 1, 30, io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdSurvey());
        if (!sealed()) {
            illagerBanner(28, 3, 30, Direction.NORTH);
        }
        lit(24, 3, 25, torch(Direction.EAST));
        lit(32, 3, 29, torch(Direction.WEST));
        corbels(24, 22, 32, 30, 5);
        cobwebs(24, 22, 32, 30, 5, 0.06 * webs());
    }

    /** Candles on a table: lit where the pillagers keep the place, burnt out when sealed. */
    private BlockState candles(int count) {
        return Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, count)
                .setValue(net.minecraft.world.level.block.CandleBlock.LIT, !sealed());
    }

    /** A barrel rolling {@code table} when opened (none: an empty barrel). Sets only the table and seed: thread safe. */
    private void barrel(int x, int y, int z, ResourceKey<LootTable> table) {
        set(x, y, z, Blocks.BARREL.defaultBlockState());
        if (table != null && inClip(x, y, z))
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at(x, y, z).asLong()), at(x, y, z), table);
    }

    /** The cells, east of the storeroom: an aisle, three barred cells; the pillagers keep an allay in one. */
    private void cells() {
        shell(21, 0, 31, 33, 5, 43);
        floor(22, 32, 32, 42, 0);
        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, true).setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, true);
        for (int x = 22; x <= 32; x++)
            for (int y = 1; y <= 4; y++) set(x, y, 36, x == 25 || x == 29 ? pillar(x, y, 36) : bars);
        for (int z = 37; z <= 42; z++)
            for (int y = 1; y <= 4; y++) {
                set(25, y, z, wall(25, y, z));
                set(29, y, z, wall(29, y, z));
            }
        // One door broken open (two when sealed, the bars rusted through); in use, two shut and the third stands empty.
        if (kind != StrongholdKind.STUDY) fill(23, 1, 36, 23, 2, 36, AIR);
        else {
            cellDoor(24, 25);
            cellDoor(28, 29);
        }
        if (sealed() || kind == StrongholdKind.STUDY) fill(31, 1, 36, 31, 2, 36, AIR);
        set(22, 1, 42, Blocks.BONE_BLOCK.defaultBlockState());
        set(24, 1, 41, Blocks.COBWEB.defaultBlockState());
        fill(31, 3, 41, 31, 4, 41, CHAIN);
        set(32, 1, 42, sealed() ? Blocks.SKELETON_SKULL.defaultBlockState() : Blocks.HAY_BLOCK.defaultBlockState());
        barrel(32, 1, 32, io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdSupplies());
        set(31, 1, 32, Blocks.CRAFTING_TABLE.defaultBlockState());
        lit(22, 3, 33, torch(Direction.EAST));
        lit(32, 3, 34, torch(Direction.WEST));
        cobwebs(22, 32, 32, 42, 4, 0.06 * webs());
        if (kind == StrongholdKind.CAMP) allay(27, 40);
        if (kind == StrongholdKind.STUDY) {
            int n = StrongholdConfig.studyAllays();
            if (n > 0) allay(23, 40);
            if (n > 1) allay(27, 40);
        }
    }

    /** An iron door in the cells' bars at {@code x}, a lever on the pillar beside it ({@code pillar}), on the aisle's side. */
    private void cellDoor(int x, int pillar) {
        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH);
        set(x, 1, 36, door);
        set(x, 2, 36, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        // A jamb on its other side: bars don't hold on to a door, and an Allay fits through what is left open beside them.
        for (int y = 1; y <= 2; y++) set(2 * x - pillar, y, 36, wall(2 * x - pillar, y, 36));
        set(pillar, 2, 35, Blocks.LEVER.defaultBlockState().setValue(net.minecraft.world.level.block.LeverBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL));
    }

    private void allay(int x, int z) {
        if (!inClip(x, 1, z)) return;
        var allay = EntityType.ALLAY.create(level().getLevel());
        if (allay == null) return;
        BlockPos at = at(x, 1, z);
        allay.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        allay.setPersistenceRequired();
        level().addFreshEntityWithPassengers(allay);
    }

    /** An Illager banner on a wall: {@code facing} is the way it faces, out from the wall. */
    private void illagerBanner(int x, int y, int z, Direction facing) {
        set(x, y, z, Blocks.WHITE_WALL_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, facing));
        if (inClip(x, y, z) && level().getBlockEntity(at(x, y, z)) instanceof net.minecraft.world.level.block.entity.BannerBlockEntity be)
            be.fromItem(net.minecraft.world.entity.raid.Raid.getLeaderBannerInstance(level().holderLookup(Registries.BANNER_PATTERN)), net.minecraft.world.item.DyeColor.WHITE);
    }

    /** Whoever holds it, inside: kept to the stronghold (persistent, home saved like the camp's). */
    private void garrisoned() {
        switch (kind) {
            case CAMP -> post(EntityType.PILLAGER, CAMP_POSTS, EndOverhaulConfig.strongholdInsidePillagers(), 700);
            case HOLD -> post(EntityType.VINDICATOR, HOLD_POSTS, StrongholdConfig.holdVindicators(rand(720)), 730);
            case STUDY -> {
                post(EntityType.EVOKER, EVOKER_POSTS, StrongholdConfig.studyEvokers(), 740);
                post(EntityType.VINDICATOR, GUARD_POSTS, StrongholdConfig.studyVindicators(), 750);
            }
            case SEALED -> {
            }
        }
    }

    private void post(EntityType<? extends net.minecraft.world.entity.monster.AbstractIllager> who, List<Post> posts, int n, int salt) {
        int put = 0;
        for (Post p : posts) {
            StrongholdPlan.Placed room = p.room == null ? null : placed(p.room);
            if (p.room != null && room == null) continue;
            if (put++ >= n) return;
            float yaw = (float) (rand(salt + put) * 360);
            in(room, () -> stand(who, p.x, p.z, yaw));
        }
    }

    private void stand(EntityType<? extends net.minecraft.world.entity.monster.AbstractIllager> who, int x, int z, float yaw) {
        if (!inClip(x, 1, z)) return; // spawned from its own chunk only
        BlockPos at = at(x, 1, z);
        if (!level().getBlockState(at).getCollisionShape(level(), at).isEmpty()
                || !level().getBlockState(at.above()).getCollisionShape(level(), at.above()).isEmpty()) return;
        var p = who.create(level().getLevel());
        if (p == null) return;
        int radius = EndOverhaulConfig.strongholdInsideRadius();
        BlockPos keep = origin.offset(KEEP);
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        p.finalizeSpawn(level(), level().getCurrentDifficultyAt(at), net.minecraft.world.entity.MobSpawnType.STRUCTURE, null);
        p.setPersistenceRequired();
        p.setCanJoinRaid(false); // a raid on a village near by would call it out of here
        p.restrictTo(keep, radius);
        p.getPersistentData().putIntArray(StrongholdCampPiece.HOME_KEY, new int[] {keep.getX(), keep.getY(), keep.getZ(), radius});
        level().addFreshEntityWithPassengers(p);
    }

    /** Time's work on a sealed stronghold: ceilings down in the bigger rooms, floors broken to gravel, sculk crept in below y 0. */
    private void decay() {
        // The library, on its west side: clear of the passage there, if it has one.
        boolean south = rooms.stream().noneMatch(p -> p.slot() == StrongholdPlan.Slot.LIBRARY && !p.east() && p.door() > 26);
        caveIn(7, south ? 28 : 24, 0, 7, 2);
        caveIn(11, 18, 0, 5, 1); // the corridor
        fill(10, 2, 17, 10, 3, 19, AIR); // it is narrow: one side of the heap stays low enough to climb
        for (StrongholdPlan.Placed p : rooms)
            in(p, switch (p.room()) {
                case GUARDROOM -> () -> caveIn(-5, 15, 0, 6, 2);
                case CISTERN -> () -> caveIn(-11, 29, 0, 6, 1); // its walk
                case MAP_ROOM -> () -> caveIn(30, 24, 0, 6, 2);
                case CELLS -> () -> caveIn(31, 33, 0, 5, 1); // their aisle
            });
        for (BoundingBox b : interiors)
            for (int x = b.minX(); x <= b.maxX(); x++)
                for (int z = b.minZ(); z <= b.maxZ(); z++) {
                    int y = b.minY() - 1;
                    if (!inClip(x, y, z) || roll(x, y, z, 89) >= 0.14) continue;
                    BlockState there = level().getBlockState(at(x, y, z));
                    if (!(there.is(Blocks.STONE_BRICKS) || there.is(Blocks.MOSSY_STONE_BRICKS) || there.is(Blocks.CRACKED_STONE_BRICKS)
                            || there.is(Blocks.POLISHED_ANDESITE) || there.is(Blocks.SMOOTH_STONE))) continue;
                    boolean low = origin.getY() + y < 0;
                    double r = roll(x, y, z, 90);
                    set(x, y, z, low && r < 0.4 ? Blocks.SCULK.defaultBlockState() : r < 0.7 ? Blocks.GRAVEL.defaultBlockState() : rock(x, y, z));
                }
    }
}
