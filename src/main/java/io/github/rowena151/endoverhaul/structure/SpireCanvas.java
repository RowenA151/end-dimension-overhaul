package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModGround;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The sparse block map the Eyrie Spire is drawn into ({@link SpireBlueprint}, {@link SpireDressing}), with its seeded
 * generator, a per-position hash for palette noise, and the block states the Spire is built from. Not shared between
 * threads while it is being drawn; the finished map is.
 */
final class SpireCanvas {
    final Map<Long, BlockState> s = new LinkedHashMap<>();
    /** Which of the Spire's variants this is (0 is the design's scene as drawn). */
    final int variant;
    private long seed;

    SpireCanvas(long seed, int variant) {
        this.seed = seed;
        this.variant = variant;
    }

    /** The scene's Park-Miller generator, so variant 0 keeps the design's break, shards and debris. */
    double r() {
        seed = (seed * 16807) % 2147483647;
        return seed / 2147483647.0;
    }

    /** A stable per-position value in [0, 1), independent of drawing order: palette noise. */
    double at(int x, int y, int z, int salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L ^ (salt + 31L * variant) * 0x27D4EB2F165667C5L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }

    void put(BlockState b, int x, int y, int z) {
        s.put(BlockPos.asLong(x, y, z), b);
    }

    /** Puts only where nothing is drawn yet. */
    void add(BlockState b, int x, int y, int z) {
        s.putIfAbsent(BlockPos.asLong(x, y, z), b);
    }

    void del(int x, int y, int z) {
        s.remove(BlockPos.asLong(x, y, z));
    }

    boolean has(int x, int y, int z) {
        return s.containsKey(BlockPos.asLong(x, y, z));
    }

    BlockState get(int x, int y, int z) {
        return s.get(BlockPos.asLong(x, y, z));
    }

    // --- the octagonal plan the towers are drawn on (scenes.js oct/edge/isDiag)

    static boolean oct(int x, int z, int r) {
        return Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * .72) <= r + .01;
    }

    static boolean edge(int x, int z, int r) {
        return oct(x, z, r) && !oct(x, z, r - 1);
    }

    static boolean diag(int x, int z) {
        return Math.abs(Math.abs(x) - Math.abs(z)) <= 1 && Math.abs(x) > 1;
    }

    /** The side facing the centre (for flares and roofs, a stair's tall side). */
    static Direction inward(int x, int z) {
        return Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
    }

    static Direction toward(int dx, int dz) {
        return dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // --- blocks

    static BlockState purpur() { return Blocks.PURPUR_BLOCK.defaultBlockState(); }
    static BlockState pillar() { return Blocks.PURPUR_PILLAR.defaultBlockState(); }
    static BlockState pillar(Direction.Axis a) { return Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }
    static BlockState crumbled() { return ModCities.CRUMBLED_PURPUR.get().defaultBlockState(); }
    static BlockState crumbledPillar() { return ModCities.CRUMBLED_PURPUR_PILLAR.get().defaultBlockState(); }
    static BlockState crumbledSlab(boolean top) {
        return ModCities.CRUMBLED_PURPUR_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }
    static BlockState crumbledStairs(Direction facing, boolean top) {
        return ModCities.CRUMBLED_PURPUR_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
    static BlockState esb() { return Blocks.END_STONE_BRICKS.defaultBlockState(); }
    static BlockState esbSlab(boolean top) { return Blocks.END_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }
    static BlockState esbStairs(Direction facing, boolean top) {
        return Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
    static BlockState crackedBricks() { return io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState(); }
    static BlockState carvedBricks() { return io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState(); }
    static BlockState crying() { return Blocks.CRYING_OBSIDIAN.defaultBlockState(); }
    static BlockState obsidian() { return Blocks.OBSIDIAN.defaultBlockState(); }
    static BlockState slab(boolean top) { return Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }
    static BlockState stairs(Direction facing, boolean top) {
        return Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
    static BlockState pane() { return Blocks.MAGENTA_STAINED_GLASS_PANE.defaultBlockState(); }
    static BlockState wall() { return Blocks.END_STONE_BRICK_WALL.defaultBlockState(); }
    static BlockState slateWall() { return ModGround.VOID_SLATE_BRICK_WALL.get().defaultBlockState(); }
    static BlockState rod(Direction d) { return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, d); }
    static BlockState voidSlate() { return ModGround.VOID_SLATE.get().defaultBlockState(); }
    static BlockState slateBricks() { return ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(); }
    static BlockState cobbledSlate() { return ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(); }
    static BlockState polishedSlate() { return ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(); }
    static BlockState slateTiles() { return ModGround.VOID_SLATE_TILES.get().defaultBlockState(); }
    static BlockState slateBrickStairs(Direction facing, boolean top) {
        return ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
    static BlockState slateBrickSlab(boolean top) {
        return ModGround.VOID_SLATE_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }
    static BlockState polishedSlateStairs(Direction facing, boolean top) {
        return ModGround.POLISHED_VOID_SLATE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
    static BlockState scorched() { return ModGround.SCORCHED_END_STONE.get().defaultBlockState(); }
    static BlockState scorchedBricks() { return ModGround.SCORCHED_END_STONE_BRICKS.get().defaultBlockState(); }
    static BlockState crusted() { return ModGround.CRUSTED_END_STONE.get().defaultBlockState(); }
    static BlockState pith(Direction.Axis a) {
        return io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, a);
    }
    static BlockState chorus(Direction... sides) {
        BlockState s = Blocks.CHORUS_PLANT.defaultBlockState();
        for (Direction d : Direction.values()) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), false);
        for (Direction d : sides) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), true);
        return s;
    }
    static BlockState flower() { return Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5); }
    static BlockState chain() { return Blocks.CHAIN.defaultBlockState(); }

    /** The lamps inside, of the End's own froglight, and the eyes in the horn, which burn abyss cyan. */
    static BlockState froglight() { return io.github.rowena151.endoverhaul.registry.ModTearPond.PALE_FROGLIGHT.get().defaultBlockState(); }
    static BlockState eye() { return io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState(); }
    static BlockState tiles() { return ModGround.VOID_SLATE_TILES.get().defaultBlockState(); }
    static BlockState polishedSlateSlab(boolean top) {
        return ModGround.POLISHED_VOID_SLATE_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }
    static BlockState polishedSlateWall() { return ModGround.POLISHED_VOID_SLATE_WALL.get().defaultBlockState(); }
    static BlockState cobbledSlateStairs(Direction facing, boolean top) {
        return ModGround.COBBLED_VOID_SLATE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
    static BlockState bud(net.minecraft.world.level.block.Block b, Direction facing) {
        return b.defaultBlockState().setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, facing);
    }
    static BlockState crystal() { return bud(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_CLUSTER.get(), Direction.UP); }
    static BlockState crystalBud() { return bud(io.github.rowena151.endoverhaul.registry.ModShelf.LARGE_SHELF_CRYSTAL_BUD.get(), Direction.UP); }
    static BlockState coral() { return io.github.rowena151.endoverhaul.registry.ModCoral.DOMAIN_CORAL.get().defaultBlockState(); }
    static BlockState coralFan() { return io.github.rowena151.endoverhaul.registry.ModCoral.DOMAIN_CORAL_FAN.get().defaultBlockState(); }
    static BlockState bleachedFan() { return io.github.rowena151.endoverhaul.registry.ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get().defaultBlockState(); }
    static BlockState scales() { return io.github.rowena151.endoverhaul.registry.ModDragon.SCALE_PILE.get().defaultBlockState(); }
    static BlockState moss() { return ModGround.BREATH_MOSS_CARPET.get().defaultBlockState(); }
    /** The Spire's cache (T22c, Round 3): a Cracked Vault, opened by hand once per player, never an Overworld chest. */
    static BlockState cache(Direction facing) {
        return io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, facing);
    }

    // --- the palette: void slate at the root, weathered purpur toward the crown

    /**
     * A wall block of the Spire at (x, y, z): the dark Void Slate family near the ground giving way, in noisy patches
     * (never bands), to pale End Stone Brick and then weathered purpur higher up; a rare crying obsidian vein.
     */
    BlockState stone(int x, int y, int z) {
        double t = Math.max(0, Math.min(1, (y - 4) / 32.0));
        double n = smooth(x / 3.0, y / 2.5, z / 3.0, 31) * .8 + at(x, y, z, 32) * .2;
        double h = n - (t * 1.15 - .06);
        double k = at(x, y, z, 33);
        if (h > .07) {
            // One coursed wall of brick with rough patches in it: the ribs are the dressed stone, so they stand out.
            if (k > .985) return y < 8 ? obsidian() : crying();
            // over the slate root the First's own pale brick, its lower edge ragged, so the dark ribs stand out on it
            // (the lower tower only: a lone pale block in the upper one's purpur looked like a mistake)
            if (y <= 17 && y > 2 + 3.5 * smooth(x / 3.0, 0, z / 3.0, 38)) return k < .12 ? crackedBricks() : esb();
            return smooth(x / 3.0, y / 2.0, z / 3.0, 37) > .62 ? cobbledSlate() : slateBricks();
        }
        // the seam between the two: weathered purpur, crumbling where it meets the slate
        if (h > -.04) return k < .8 ? crumbled() : cobbledSlate();
        if (smooth(x / 2.5, y / 2.0, z / 2.5, 36) < .45 - .15 * t) return crumbled();
        return k < .985 ? purpur() : crying();
    }

    /** Smooth value noise in [0, 1): the position hash interpolated between lattice points, so patches have soft edges. */
    double smooth(double x, double y, double z, int salt) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = fade(x - ix), fy = fade(y - iy), fz = fade(z - iz);
        double v = 0;
        for (int dx = 0; dx <= 1; dx++)
            for (int dy = 0; dy <= 1; dy++)
                for (int dz = 0; dz <= 1; dz++)
                    v += at(ix + dx, iy + dy, iz + dz, salt) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        return v;
    }

    private static double fade(double f) {
        return f * f * (3 - 2 * f);
    }

    /** The stair of a wall block's own material (for smoothing a taper), or null if it has none. */
    static BlockState stairOf(BlockState m, Direction facing) {
        if (m.is(Blocks.PURPUR_BLOCK)) return stairs(facing, false);
        if (m.is(ModCities.CRUMBLED_PURPUR.get())) return crumbledStairs(facing, false);
        if (m.is(Blocks.END_STONE_BRICKS) || m.is(crackedBricks().getBlock())) return esbStairs(facing, false);
        if (m.is(ModGround.POLISHED_VOID_SLATE.get())) return polishedSlateStairs(facing, false);
        if (m.is(ModGround.VOID_SLATE_BRICKS.get()) || m.is(ModGround.VOID_SLATE_TILES.get())) return slateBrickStairs(facing, false);
        if (m.is(ModGround.COBBLED_VOID_SLATE.get())) return cobbledSlateStairs(facing, false);
        return null;
    }

    /** A rib's block: the dark bones of the Spire, dressed Void Slate jointed with obsidian, a rare vein of crying obsidian. */
    BlockState rib(int x, int y, int z) {
        if (at(x, y, z, 34) < .03) return crying();
        return Math.floorMod(y, 5) == 4 ? obsidian() : polishedSlate();
    }

    // --- shapes

    void flareTop(int y, int r, int cx, int cz) {
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++)
                if (edge(x, z, r)) put(diag(x, z) ? slab(true) : stairs(inward(x, z), true), cx + x, y, cz + z);
    }

    void lipRing(int y, int r, BlockState m, int cx, int cz) {
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++)
                if (edge(x, z, r)) put(m, cx + x, y, cz + z);
    }

    void stairRing(int y, int r, int cx, int cz) {
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++)
                if (edge(x, z, r)) put(diag(x, z) ? slab(false) : stairs(inward(x, z), false), cx + x, y, cz + z);
    }

    void disc(int y, int r, BlockState m, int cx, int cz) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                if (oct(x, z, r)) put(m, cx + x, y, cz + z);
    }

    /** A chorus stem up the wall with one branch, flowering at both tips (scenes.js stalk). */
    void stalk(int x, int y, int z, int h, int dx, int dz) {
        for (int i = 0; i < h; i++) put(chorus(Direction.UP, Direction.DOWN), x, y + i, z);
        int bx = x + dx, bz = z + dz;
        Direction out = toward(dx, dz);
        put(chorus(Direction.DOWN, Direction.UP, out.getOpposite()), bx, y + h, bz);
        put(chorus(Direction.UP, Direction.DOWN, out), x, y + h, z);
        put(chorus(Direction.DOWN, Direction.UP), bx, y + h + 1, bz);
        put(flower(), bx, y + h + 2, bz);
        put(flower(), x, y + h + 1, z);
    }

    /**
     * A purpur wall block, weathered: crumbled purpur with chance {@code decay} (clumped by the position hash so the
     * crumbling comes in patches, not salt and pepper); the pillars at the corners crumble the same way.
     */
    BlockState weathered(BlockState m, int x, int y, int z, double decay) {
        double n = at(x >> 1, y >> 1, z >> 1, 7) * .6 + at(x, y, z, 8) * .4;
        if (n >= decay) return m;
        if (m.is(Blocks.PURPUR_BLOCK)) return crumbled();
        if (m.is(Blocks.PURPUR_PILLAR)) return crumbledPillar().setValue(RotatedPillarBlock.AXIS, m.getValue(RotatedPillarBlock.AXIS));
        if (m.is(Blocks.PURPUR_SLAB)) return crumbledSlab(m.getValue(SlabBlock.TYPE) == SlabType.TOP);
        if (m.is(Blocks.PURPUR_STAIRS)) return crumbledStairs(m.getValue(StairBlock.FACING), m.getValue(StairBlock.HALF) == Half.TOP);
        return m;
    }
}
