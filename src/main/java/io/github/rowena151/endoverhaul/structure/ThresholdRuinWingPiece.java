package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A side wing off the Threshold Ruin's hall: a corridor through the hall's side wall and a room, one of
 * {@link #VARIANTS} kinds: the surveyors' archive, the builders' crypt, the survey room with its orrery and floor map
 * of the cluster, or a room the ceiling came down on. Its own piece, so the terrain is sealed round it alone. Built
 * in the main piece's coordinates (same origin), mirrored for the east side.
 */
public class ThresholdRuinWingPiece extends RuinBuild {
    public static final int VARIANTS = 4;
    private final boolean east;
    private final int variant;

    public ThresholdRuinWingPiece(BlockPos origin, long seed, boolean east, int variant) {
        super(ModStructures.THRESHOLD_RUIN_WING_PIECE.get(), origin, seed, east
                ? new BoundingBox(origin.getX() + 22, origin.getY() - 1, origin.getZ() + 16, origin.getX() + 36, origin.getY() + 9, origin.getZ() + 30)
                : new BoundingBox(origin.getX() - 14, origin.getY() - 1, origin.getZ() + 16, origin.getX(), origin.getY() + 9, origin.getZ() + 30));
        this.east = east;
        this.variant = variant;
    }

    public ThresholdRuinWingPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.THRESHOLD_RUIN_WING_PIECE.get(), tag);
        this.east = tag.getBoolean("east");
        this.variant = tag.getInt("variant");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("east", east);
        tag.putInt("variant", variant);
    }

    /** Main-piece x of wing depth {@code u}: 0 the room's inner wall (by the corridor), 9 its outer wall. */
    private int x(int u) {
        return east ? 26 + u : -4 - u;
    }

    /** Toward the outer wall. */
    private Direction out() {
        return east ? Direction.EAST : Direction.WEST;
    }

    private void put(int u, int y, int z, BlockState s) {
        set(x(u), y, z, s);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        int c0 = east ? 22 : -3, c1 = east ? 25 : 0; // the corridor's x range
        encase(Math.min(c0, c1), 0, 21, Math.max(c0, c1), 5, 25);
        encase(Math.min(x(0), x(9)), 0, 17, Math.max(x(0), x(9)), 8, 29);
        corridor(Math.min(c0, c1), Math.max(c0, c1));
        shell(Math.min(x(0), x(9)), 0, 17, Math.max(x(0), x(9)), 8, 29);
        for (int u = 1; u <= 8; u++)
            for (int z = 18; z <= 28; z++) put(u, 0, z, (u + z) % 3 == 0 ? OBSIDIAN : wall(x(u), 0, z));
        // The doorway from the corridor, framed.
        for (int z = 22; z <= 24; z++)
            for (int y = 1; y <= 3; y++) put(0, y, z, AIR);
        for (int y = 1; y <= 3; y++) {
            put(0, y, 21, pillar(x(0), y, 21));
            put(0, y, 25, pillar(x(0), y, 25));
        }
        corbels(Math.min(x(1), x(8)), 18, Math.max(x(1), x(8)), 28, 7);
        for (int z : new int[] {18, 28}) {
            pilaster(x(1), z, 0, 7, z == 18 ? Direction.SOUTH : Direction.NORTH);
            pilaster(x(8), z, 0, 7, z == 18 ? Direction.SOUTH : Direction.NORTH);
        }
        switch (Math.floorMod(variant, VARIANTS)) {
            case 0 -> archive();
            case 1 -> crypt();
            case 2 -> survey();
            default -> collapsed();
        }
        cobwebs(Math.min(x(1), x(8)), 18, Math.max(x(1), x(8)), 28, 6, variant == 1 ? 0.12 : 0.06);
        roots(Math.min(x(1), x(8)), 18, Math.max(x(1), x(8)), 28, 7, 0.05);
    }

    private void corridor(int x0, int x1) {
        for (int x = x0; x <= x1; x++)
            for (int z = 21; z <= 25; z++)
                for (int y = 0; y <= 5; y++) {
                    boolean edge = z == 21 || z == 25 || y == 0 || y == 5;
                    set(x, y, z, edge ? (y == 0 && z > 21 && z < 25 ? ((x + z) % 2 == 0 ? OBSIDIAN : wall(x, y, z)) : wall(x, y, z)) : AIR);
                }
        for (int x = x0; x <= x1; x++) {
            set(x, 4, 22, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.NORTH, true));
            set(x, 4, 24, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.SOUTH, true));
        }
        int mid = (x0 + x1) / 2;
        sconce(mid, 4, 23, Direction.DOWN);
        // A step of worn treads in its middle, where it passes under the hall's foundations.
        if (roll(mid, 1, 23, 51) < 0.5) set(mid + (east ? 1 : -1), 1, 23, slab(Blocks.END_STONE_BRICK_SLAB, false));
    }

    /** Murals on the outer wall: the room's purpose. */
    private void farMural(int design) {
        // Seen from the room, the outer wall's left end: northmost on the east side, southmost on the west.
        mural(x(9), 5, east ? 21 : 25, out(), design, 5, 4);
    }

    /** The surveyors' archive: shelves along both long walls, a reading table, candles. */
    private void archive() {
        for (int u = 2; u <= 7; u++)
            for (int z : new int[] {18, 28})
                for (int y = 1; y <= 3; y++) {
                    double r = roll(x(u), y, z, 61);
                    BlockState s = r < 0.15 ? AIR : r < 0.35 ? Blocks.CHISELED_BOOKSHELF.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, z == 18 ? Direction.SOUTH : Direction.NORTH)
                            : r < 0.45 ? wall(x(u), y, z) : Blocks.BOOKSHELF.defaultBlockState();
                    put(u, y, z, s);
                }
        // The reading table down the middle: upside-down stairs as its top, candles on it.
        for (int u = 3; u <= 6; u++) {
            put(u, 1, 23, stair(Blocks.PURPUR_STAIRS, u < 5 ? out().getOpposite() : out(), true));
            if (roll(x(u), 2, 23, 63) < 0.5) candles(x(u), 2, 23, 64);
        }
        for (int u : new int[] {3, 6})
            for (int z : new int[] {22, 24}) put(u, 1, z, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, z == 22 ? Direction.SOUTH : Direction.NORTH));
        put(8, 1, 20, Blocks.DECORATED_POT.defaultBlockState());
        put(8, 1, 26, Blocks.DECORATED_POT.defaultBlockState());
        sconce(x(9) - out().getStepX(), 5, 20, Direction.DOWN);
        sconce(x(9) - out().getStepX(), 5, 26, Direction.DOWN);
        farMural(2);
    }

    /** The builders' crypt: four stone coffins, some lids broken or slid aside, under hanging chains. */
    private void crypt() {
        for (int[] c : new int[][] {{2, 20}, {6, 20}, {2, 26}, {6, 26}}) {
            int u0 = c[0], z = c[1];
            double r = roll(x(u0), 1, z, 71);
            for (int u = u0; u < u0 + 3; u++) {
                put(u, 1, z, wall(x(u), 1, z));
                if (r < 0.55) put(u, 2, z, slab(u == u0 + 1 && r < 0.2 ? io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_SLAB.get() : Blocks.PURPUR_SLAB, false));
            }
            if (r >= 0.55 && r < 0.8) put(u0 + 1, 1, z + (z < 23 ? 1 : -1), slab(Blocks.PURPUR_SLAB, false)); // the lid slid off
            put(u0 - 1 < 1 ? u0 + 3 : u0 - 1, 1, z, Blocks.END_ROD.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP));
        }
        BlockState chain = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
        for (int u : new int[] {3, 7})
            for (int z : new int[] {20, 26}) {
                int len = 2 + (int) (roll(x(u), 0, z, 73) * 3);
                for (int y = 8 - len; y <= 7; y++) put(u, y, z, chain);
                put(u, 7 - len, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            }
        for (int z = 21; z <= 25; z++) put(8, 1, z, (z & 1) == 0 ? Blocks.SKELETON_SKULL.defaultBlockState() : AIR);
        farMural(3);
    }

    /** The survey room: the cluster laid out in the floor round an orrery of end rods. */
    private void survey() {
        int cu = 5, cz = 23; // the Eyrie
        for (int u = 1; u <= 8; u++)
            for (int z = 18; z <= 28; z++) {
                double d = Math.hypot(u - 4.5, z - cz);
                if (d > 3.6 && d < 4.4) put(u, 0, z, OBSIDIAN);
                else if (d <= 3.6) put(u, 0, z, Blocks.END_STONE.defaultBlockState());
            }
        // The satellites: crying obsidian points round the ring.
        int n = 4 + (int) (roll(x(cu), 0, cz, 81) * 3);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + roll(i, 0, 0, 82);
            put((int) Math.round(4.5 + Math.cos(a) * 3), 0, (int) Math.round(cz + Math.sin(a) * 3), CRYING);
        }
        for (int y = 1; y <= 2; y++) put(cu, y, cz, PILLAR);
        put(cu, 3, cz, Blocks.END_ROD.defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL)
            set(x(cu) + d.getStepX(), 2, cz + d.getStepZ(), Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, d));
        for (int z : new int[] {19, 27})
            for (int u : new int[] {2, 7}) candles(x(u), 1, z, 84 + u + z);
        farMural(2);
    }

    /** A room the ceiling came down on: a great heap in the middle, the way round it at the walls. */
    private void collapsed() {
        caveIn(x(5), 23, 0, 8, 3);
        put(2, 1, 19, Blocks.DECORATED_POT.defaultBlockState());
        sconce(x(9) - out().getStepX(), 4, 19, Direction.DOWN);
        farMural(0);
    }
}
