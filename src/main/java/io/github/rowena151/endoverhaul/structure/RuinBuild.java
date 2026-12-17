package io.github.rowena151.endoverhaul.structure;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * The Threshold Ruin's building kit: its weathered End-stone palette, the rock it was cut into, inset murals,
 * pilasters, corbels and the Overworld's slow work on it (cobwebs, hanging roots, fallen ceiling). Every roll is
 * seeded from the world seed, the ruin's origin and the position, so the chunks the ruin spans agree.
 */
abstract class RuinBuild extends BuildPiece {
    static final BlockState BRICKS = Blocks.END_STONE_BRICKS.defaultBlockState();
    static final BlockState END_STONE = Blocks.END_STONE.defaultBlockState();
    static final BlockState AIR = Blocks.CAVE_AIR.defaultBlockState();
    static final BlockState PILLAR = Blocks.PURPUR_PILLAR.defaultBlockState();
    static final BlockState PURPUR = Blocks.PURPUR_BLOCK.defaultBlockState();
    static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();
    static final BlockState CRYING = Blocks.CRYING_OBSIDIAN.defaultBlockState();

    /**
     * Every open space of the whole ruin (all its pieces), in the main piece's local coordinates. The rock poured round
     * one piece never fills another's rooms, whatever order the pieces are built in.
     */
    static final List<BoundingBox> INTERIORS = List.of(
            new BoundingBox(10, 1, -1, 12, 40, 14), // the stair and its shaft (built whole by its own walls)
            new BoundingBox(2, 1, 16, 20, 8, 30), // the Keeper's hall
            new BoundingBox(7, 1, 32, 15, 5, 36), // the vault
            new BoundingBox(7, 1, 38, 15, 6, 46), // the frame room
            new BoundingBox(10, 1, 31, 12, 3, 31), new BoundingBox(10, 1, 37, 12, 3, 37), // their doorways
            new BoundingBox(-3, 1, 22, 1, 4, 24), new BoundingBox(21, 1, 22, 25, 4, 24), // the wing corridors
            new BoundingBox(-12, 1, 18, -4, 7, 28), new BoundingBox(26, 1, 18, 34, 7, 28)); // the wings

    protected RuinBuild(StructurePieceType type, BlockPos origin, long seed, BoundingBox box) {
        super(type, origin, seed, box);
    }

    protected RuinBuild(StructurePieceType type, CompoundTag tag) {
        super(type, tag);
    }

    /** A stable roll in [0, 1) for a position of this ruin. */
    protected double roll(int x, int y, int z, int salt) {
        long h = seed ^ origin.asLong() * 0x9E3779B97F4A7C15L ^ (long) salt * 0xD1B54A32D192ED03L;
        h ^= x * 0xC2B2AE3D27D4EB4FL;
        h = Long.rotateLeft(h, 31) ^ y * 0x165667B19E3779F9L;
        h = Long.rotateLeft(h, 27) ^ z * 0x85EBCA77C2B2AE63L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Coarse patchiness: the same roll over 3-block cells, so wear comes in patches, not salt and pepper. */
    protected double patch(int x, int y, int z, int salt) {
        return 0.6 * roll(Math.floorDiv(x, 3), Math.floorDiv(y, 3), Math.floorDiv(z, 3), salt) + 0.4 * roll(x, y, z, salt + 1);
    }

    /** Wall stone: End Stone Bricks, worn in patches to Worn End Stone and bare End Stone. */
    protected BlockState wall(int x, int y, int z) {
        double r = patch(x, y, z, 11);
        if (r < 0.12) return io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState();
        if (r < 0.19) return END_STONE;
        return BRICKS;
    }

    /** Purpur that has aged: mostly whole, crumbled in patches. */
    protected BlockState purpur(int x, int y, int z) {
        return patch(x, y, z, 13) < 0.3 ? io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR.get().defaultBlockState() : PURPUR;
    }

    protected BlockState pillar(int x, int y, int z) {
        return patch(x, y, z, 14) < 0.25 ? io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_PILLAR.get().defaultBlockState() : PILLAR;
    }

    /** A box of walls, floor and ceiling in the weathered mix, open inside. */
    protected void shell(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    boolean edge = x == x0 || x == x1 || y == y0 || y == y1 || z == z0 || z == z1;
                    set(x, y, z, edge ? wall(x, y, z) : AIR);
                }
    }

    /** The rock the builders cut into, around every face of a box: deepslate deep down, stone and tuff above. */
    protected BlockState rock(int x, int y, int z) {
        int wy = origin.getY() + y;
        double r = roll(x, y, z, 17);
        if (wy < 0) return r < 0.15 ? Blocks.TUFF.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
        return r < 0.2 ? Blocks.TUFF.defaultBlockState() : r < 0.3 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    /**
     * Seals a box's outer skin (one block out from it) where a cave, an aquifer or lava reached it: air and fluids
     * there become rock, so no water pours in and no cave opens into a room. Never into any of the ruin's own rooms.
     */
    protected void encase(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0 - 1; x <= x1 + 1; x++)
            for (int y = y0 - 1; y <= y1 + 1; y++)
                for (int z = z0 - 1; z <= z1 + 1; z++) {
                    boolean skin = x == x0 - 1 || x == x1 + 1 || y == y0 - 1 || y == y1 + 1 || z == z0 - 1 || z == z1 + 1;
                    if (!skin || !inClip(x, y, z) || inside(x, y, z)) continue;
                    BlockPos p = at(x, y, z);
                    BlockState there = level().getBlockState(p);
                    if (there.isAir() || !there.getFluidState().isEmpty() || !there.isSolid()) set(x, y, z, rock(x, y, z));
                }
    }

    static boolean inside(int x, int y, int z) {
        for (BoundingBox b : INTERIORS) if (b.isInside(x, y, z)) return true;
        return false;
    }

    protected static BlockState stair(net.minecraft.world.level.block.Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    protected static BlockState slab(net.minecraft.world.level.block.Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    /**
     * A pilaster against a wall: a purpur column standing one block proud of the wall from floor to ceiling, on a
     * slab plinth, under a capital of upside-down stairs flaring into the ceiling. {@code out} faces into the room.
     */
    protected void pilaster(int x, int z, int y0, int y1, Direction out) {
        set(x, y0, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
        for (int y = y0 + 1; y < y1; y++) set(x, y, z, pillar(x, y, z));
        set(x, y1, z, stair(Blocks.PURPUR_STAIRS, out.getOpposite(), true));
        Direction side = out.getClockWise();
        set(x + side.getStepX(), y1, z + side.getStepZ(), stair(Blocks.END_STONE_BRICK_STAIRS, side.getOpposite(), true));
        set(x - side.getStepX(), y1, z - side.getStepZ(), stair(Blocks.END_STONE_BRICK_STAIRS, side, true));
    }

    /** Corbels along a ceiling edge: upside-down stairs where wall meets ceiling, the room's inner line. */
    protected void corbels(int x0, int z0, int x1, int z1, int y) {
        for (int x = x0; x <= x1; x++) {
            set(x, y, z0, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.NORTH, true));
            set(x, y, z1, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.SOUTH, true));
        }
        for (int z = z0 + 1; z < z1; z++) {
            set(x0, y, z, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.WEST, true));
            set(x1, y, z, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.EAST, true));
        }
    }

    /** Murals (rows top first): O obsidian, C crying obsidian, P purpur, Q purpur pillar, W Worn End Stone, . End Stone. */
    static final String[][] MURALS = {
            {".PPPPP.", "PWOOOWP", "POCCCOP", "PWOOOWP", ".PPPPP."}, // the Eye
            {"O.....O", ".O...O.", "..OCO..", ".WWWWW.", "..WWW.."}, // a dragon over the island
            {"C.....C", "...O...", ".C.OO.C", "...O...", "C.....C"}, // the cluster: the Eyrie and its satellites
            {"..Q.Q..", "..Q.Q..", ".PPPPP.", ".POCOP.", ".PPPPP."}, // the Keeper in its chains
            {"QQQQQQQ", "Q.OOO.Q", "Q.OCO.Q", "Q.OOO.Q", "QQQQQQQ"}, // the frame, an Eye set in it
    };
    /** The same pictures drawn for a narrow, tall panel (three wide), so a bay between pilasters still reads. */
    static final String[][] MURALS_TALL = {
            {"PPP", "POP", "OCO", "POP", "PPP"},
            {"O.O", ".O.", "OCO", "WWW", ".W."},
            {"C.C", ".O.", "COC", ".O.", "C.C"},
            {"Q.Q", "Q.Q", "PPP", "OCO", "PPP"},
            {"QQQ", "QOQ", "QCQ", "QOQ", "QQQ"},
    };

    /**
     * An inset mural: the wall cut back one block, the picture set into the rock behind, framed by stairs and slabs.
     * {@code (x, z)} is the wall cell at the panel's left as seen from the room, {@code into} points from the room into
     * the wall; {@code y} is the panel's top row. Some of it has flaked away, and one in four has been defaced.
     */
    protected void mural(int x, int y, int z, Direction into, int design, int width, int height) {
        String[] m = (width <= 3 ? MURALS_TALL : MURALS)[Math.floorMod(design, MURALS.length)];
        Direction right = into.getClockWise();
        for (int row = 0; row < height; row++)
            for (int col = 0; col < width; col++) {
                int wx = x + right.getStepX() * col, wz = z + right.getStepZ() * col, wy = y - row;
                int mr = row * m.length / height, mc = col * m[0].length() / width;
                char ch = m[mr].charAt(mc);
                BlockState s = switch (ch) {
                    case 'O' -> OBSIDIAN;
                    case 'C' -> CRYING;
                    case 'P' -> purpur(wx, wy, wz);
                    case 'Q' -> pillar(wx, wy, wz);
                    case 'W' -> io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState();
                    default -> Blocks.PURPUR_BLOCK.defaultBlockState(); // the ground the picture is drawn on
                };
                if (ch == 'P') s = END_STONE;
                if (roll(wx, wy, wz, 19) < 0.08) s = io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState();
                set(wx + into.getStepX(), wy, wz + into.getStepZ(), s);
                set(wx, wy, wz, AIR);
            }
        // The frame: a sill of slabs below, a lintel of upside-down stairs above.
        for (int col = -1; col <= width; col++) {
            int wx = x + right.getStepX() * col, wz = z + right.getStepZ() * col;
            if (col >= 0 && col < width) {
                set(wx, y - height, wz, slab(Blocks.END_STONE_BRICK_SLAB, true));
                set(wx, y + 1, wz, stair(Blocks.END_STONE_BRICK_STAIRS, into.getOpposite(), true));
            }
        }
    }

    /** Cobwebs in a room's upper corners and along its ceiling, thicker where nobody has been. */
    protected void cobwebs(int x0, int z0, int x1, int z1, int ceiling, double chance) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                double c = corner ? chance * 3 : edge ? chance : chance * 0.25;
                if (roll(x, ceiling, z, 23) < c && inClip(x, ceiling, z) && level().getBlockState(at(x, ceiling, z)).isAir())
                    set(x, ceiling, z, Blocks.COBWEB.defaultBlockState());
            }
    }

    /** Roots of the world above hanging through the ceiling. */
    protected void roots(int x0, int z0, int x1, int z1, int ceiling, double chance) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                if (roll(x, ceiling, z, 29) < chance && inClip(x, ceiling, z) && level().getBlockState(at(x, ceiling, z)).isAir()
                        && !level().getBlockState(at(x, ceiling + 1, z)).isAir())
                    set(x, ceiling, z, Blocks.HANGING_ROOTS.defaultBlockState());
    }

    /**
     * A fallen patch of ceiling: a ragged hole up into the rock and a heap of what came down on the floor under it
     * (gravel, tuff, broken bricks and slabs), highest in the middle. {@code (cx, cz)} is the middle, {@code floor}
     * the floor's top block y, {@code ceiling} the ceiling's y.
     */
    protected void caveIn(int cx, int cz, int floor, int ceiling, int r) {
        java.util.Map<Long, Integer> hole = new java.util.HashMap<>(); // column -> highest cut y
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r + 0.4 - roll(cx + dx, 0, cz + dz, 31) * 0.8) continue;
                int x = cx + dx, z = cz + dz;
                int up = 1 + (int) ((r - d) * 1.2 + roll(x, 1, z, 33) * 2);
                for (int y = ceiling; y <= ceiling + up; y++) set(x, y, z, AIR);
                set(x, ceiling + up + 1, z, roll(x, 2, z, 34) < 0.5 ? Blocks.GRAVEL.defaultBlockState() : rock(x, ceiling + up + 1, z));
                hole.put(net.minecraft.world.level.ChunkPos.asLong(x, z), ceiling + up);
                int heap = (int) Math.round((r - d) + roll(x, 3, z, 35) * 0.8);
                for (int h = 1; h <= heap; h++) set(x, floor + h, z, debris(x, floor + h, z));
                if (heap >= 0 && roll(x, 4, z, 36) < 0.5) set(x, floor + heap + 1, z, roll(x, 5, z, 37) < 0.5
                        ? slab(Blocks.END_STONE_BRICK_SLAB, false) : Blocks.GRAVEL.defaultBlockState());
            }
        // The hole climbs past the sealed skin: wall its sides too, so no water, lava or sand comes in through them.
        for (var e : hole.entrySet()) {
            int x = net.minecraft.world.level.ChunkPos.getX(e.getKey()), z = net.minecraft.world.level.ChunkPos.getZ(e.getKey());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ();
                Integer theirs = hole.get(net.minecraft.world.level.ChunkPos.asLong(nx, nz));
                for (int y = ceiling + 1; y <= e.getValue() + 1; y++) {
                    if (theirs != null && y <= theirs + 1) continue;
                    if (!inClip(nx, y, nz)) continue;
                    BlockState there = level().getBlockState(at(nx, y, nz));
                    if (there.isAir() || !there.getFluidState().isEmpty() || !there.isSolid()) set(nx, y, nz, rock(nx, y, nz));
                }
            }
        }
    }

    protected BlockState debris(int x, int y, int z) {
        double r = roll(x, y, z, 39);
        if (r < 0.35) return Blocks.GRAVEL.defaultBlockState();
        if (r < 0.55) return rock(x, y, z);
        if (r < 0.8) return wall(x, y, z);
        return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
    }

    /** A lit end rod sconce on a wall, pointing into the room. */
    protected void sconce(int x, int y, int z, Direction out) {
        set(x, y, z, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, out));
    }

    /** A cluster of purple candles, burning (the First's light, left by the last of the builders). */
    protected void candles(int x, int y, int z, int salt) {
        int n = 1 + (int) (roll(x, y, z, salt) * 4);
        set(x, y, z, Blocks.PURPLE_CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, n)
                .setValue(net.minecraft.world.level.block.CandleBlock.LIT, roll(x, y, z, salt + 1) < 0.6));
    }
}
