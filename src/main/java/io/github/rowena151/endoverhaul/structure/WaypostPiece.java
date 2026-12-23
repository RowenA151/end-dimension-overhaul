package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWayposts;
import io.github.rowena151.endoverhaul.worldgen.WaypostSites;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A Waypost (Ribbons landmark, change plan Dec 21): a 5×5 Void Slate Brick tower standing on the lower strip where an
 * upper strip crosses over it, End Stone Brick corners and a Chiseled band every six blocks on a corbelled course. Its
 * foot is buttressed, its doors are hooded and lit, its wall lamps sit under little hoods, and the lantern leans out over
 * the shaft on corbels under a wide eave with a finial at each corner. Inside, a stair of
 * End Stone Brick winds round a middle column lit by Pale Void Froglights, a Teal one in the wall at every turn (they show
 * outside as lit windows up the tower), from the bottom door, through a door onto
 * the upper strip, to the lantern: an open cupola (corner posts, a slab sill) holding an End Respawn Anchor that drops nothing, soul lanterns hung round it, under a hipped
 * purpur roof with a Pale Void Froglight lamp and End Rods on top. A rod juts from under the lantern toward the nearest First well. The plan is
 * {@link WaypostLayout}; heights come from the seed ({@link WaypostSites}), so nothing is read from the level.
 */
public class WaypostPiece extends BuildPiece {
    private final int door, upper, lift;
    private final boolean hasWell;
    private final int wellX, wellZ;

    /** {@code origin}: the tower's middle column on the lower strip's walk. */
    public WaypostPiece(BlockPos origin, long seed, int door, int upper, int lift, boolean hasWell, int wellX, int wellZ) {
        super(ModWayposts.WAYPOST_PIECE.get(), origin, seed, box(origin, upper, lift));
        this.door = door;
        this.upper = upper;
        this.lift = lift;
        this.hasWell = hasWell;
        this.wellX = wellX;
        this.wellZ = wellZ;
    }

    public WaypostPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModWayposts.WAYPOST_PIECE.get(), tag);
        this.door = tag.getInt("door");
        this.upper = tag.getInt("upper");
        this.lift = tag.getInt("lift");
        this.hasWell = tag.getBoolean("hasWell");
        this.wellX = tag.getInt("wellX");
        this.wellZ = tag.getInt("wellZ");
    }

    /** The piece for a seeded site. */
    public static WaypostPiece of(WaypostSites.Site s, long seed, int lift) {
        return new WaypostPiece(new BlockPos(s.x(), s.floor(), s.z()), seed, s.door(), s.upper() - s.floor(), lift, s.hasWell(), s.wellX(), s.wellZ());
    }

    private static BoundingBox box(BlockPos o, int upper, int lift) {
        int top = new WaypostLayout(0, upper, lift).lantern + 9;
        return new BoundingBox(o.getX() - 4, o.getY() - 6, o.getZ() - 4, o.getX() + 4, o.getY() + top, o.getZ() + 4);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("door", door);
        tag.putInt("upper", upper);
        tag.putInt("lift", lift);
        tag.putBoolean("hasWell", hasWell);
        tag.putInt("wellX", wellX);
        tag.putInt("wellZ", wellZ);
    }

    public BlockPos origin() {
        return origin;
    }

    public WaypostLayout layout() {
        return new WaypostLayout(door, upper, lift);
    }

    /** Where the anchor stands (world position). */
    public BlockPos anchorPos() {
        return origin.offset(0, layout().lantern, 0);
    }

    /** The way (dx, dz, a cardinal) the lantern's rod points: toward the nearest First well; null without one. */
    @Nullable
    public int[] pointer() {
        if (!hasWell) return null;
        double dx = wellX - origin.getX(), dz = wellZ - origin.getZ();
        if (Math.abs(dx) < 1 && Math.abs(dz) < 1) return null;
        return Math.abs(dx) >= Math.abs(dz) ? new int[] {dx > 0 ? 1 : -1, 0} : new int[] {0, dz > 0 ? 1 : -1};
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        WaypostLayout plan = layout();
        int top = plan.lantern;
        BlockState wall = b(ModGround.VOID_SLATE_BRICKS.get()), cracked = b(ModEndStone.CRACKED_END_STONE_BRICKS.get()),
                band = b(ModEndStone.CHISELED_END_STONE_BRICKS.get()), polished = b(ModGround.POLISHED_VOID_SLATE.get()),
                brick = b(Blocks.END_STONE_BRICKS), lamp = b(ModTearPond.PALE_FROGLIGHT.get()), air = b(Blocks.AIR);
        // Footing: a slab of Polished Void Slate under the whole tower, walls run down into the strip's rock.
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                set(x, -1, z, Math.abs(x) == 2 || Math.abs(z) == 2 ? wall : polished);
                foundation(x, -2, z, b(ModGround.COBBLED_VOID_SLATE.get()), 5);
            }
        // The shaft: walls to the lantern, air inside (cutting through the upper strip's rock), the middle column.
        for (int y = 0; y < top; y++)
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) {
                    boolean ring = Math.abs(x) == 2 || Math.abs(z) == 2;
                    if (!ring) set(x, y, z, air);
                    else if (Math.abs(x) == 2 && Math.abs(z) == 2) set(x, y, z, rand(100 + x * 5 + z + y * 31) < 0.35 ? cracked : brick);
                    else set(x, y, z, y % 6 == 5 || y == top - 1 ? band : wall);
                }
        for (int y = 0; y < top; y++) set(0, y, 0, y % 8 == 3 ? lamp : y % 8 == 7 ? band : brick);
        // The stair: one block up per cell round the middle column.
        for (int k = 0; k < plan.steps(); k++) {
            int[] c = plan.cell(k), h = plan.heading(k);
            Direction facing = Direction.getNearest(h[0], 0, h[1]);
            set(c[0], plan.stepY(k), c[1], b(Blocks.END_STONE_BRICK_STAIRS).setValue(StairBlock.FACING, facing));
        }
        for (int[] c : plan.lamps(io.github.rowena151.endoverhaul.config.WaypostConfig.lampEvery())) set(c[0], c[1], c[2], b(ModTearPond.TEAL_FROGLIGHT.get()));
        // The lantern's floor, pale so the dark anchor stands out on it, round the last steps.
        for (int[] c : WaypostLayout.RING)
            if (plan.lanternFloor(c[0], c[1], top - 1)) set(c[0], top - 1, c[1], c[0] == 0 || c[1] == 0 ? band : brick);
        // Doors: the bottom one at the stair's foot, the upper one onto the upper strip; a landing outside each.
        doorway(plan.lowerDoor(), 0);
        doorway(plan.upperDoor(), plan.upperSill() + 1);
        // The lantern: Void Slate Brick posts at the corners, a slab sill between, an open view, a roof with the lamp.
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                boolean ring = Math.abs(x) == 2 || Math.abs(z) == 2, post = Math.abs(x) == 2 && Math.abs(z) == 2;
                for (int y = top; y <= top + 2; y++) set(x, y, z, post ? brick : y == top && ring ? b(Blocks.END_STONE_BRICK_SLAB).setValue(SlabBlock.TYPE, SlabType.BOTTOM) : air);
                set(x, top + 3, z, b(Blocks.PURPUR_BLOCK));
                for (int y = top + 4; y <= top + 9; y++) set(x, y, z, air);
                // a hipped purpur roof over it, two steps up to the lamp: what shows the Waypost from the next strip
                int out = Math.max(Math.abs(x), Math.abs(z));
                if (out == 2) set(x, top + 4, z, hip(x, z));
                else set(x, top + 4, z, b(Blocks.PURPUR_BLOCK));
                if (out == 1) set(x, top + 5, z, hip(x, z));
            }
        set(0, top - 1, 0, polished);
        set(0, top, 0, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.FIXED, true));
        // The anchor's own light: a froglight in the ceiling over it, and a soul lantern hung in each corner of the room.
        set(0, top + 3, 0, b(ModTearPond.TEAL_FROGLIGHT.get()));
        for (int x = -1; x <= 1; x += 2)
            for (int z = -1; z <= 1; z += 2) set(x, top + 2, z, b(Blocks.SOUL_LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        set(0, top + 5, 0, band);
        set(0, top + 6, 0, lamp);
        set(0, top + 7, 0, b(Blocks.PURPUR_PILLAR));
        for (int y = top + 8; y <= top + 9; y++) set(0, y, 0, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        exterior(plan);
        // The rod toward the nearest First well, jutting from the band under the lantern.
        int[] p = pointer();
        // Over the upper door the hood stands where the rod would start, and carries that door's lantern: start past it.
        int[] up = plan.upperDoor();
        boolean hood = p != null && p[0] == up[0] && p[1] == up[1] && plan.upperSill() + 4 == top - 1;
        if (p != null) for (int d = hood ? 4 : 3; d <= 4; d++) set(p[0] * d, top - 1, p[1] * d, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.getNearest(p[0], 0, p[1])));
    }

    private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private static BlockState stair(Block block, int dx, int dz, boolean top) {
        return b(block).setValue(StairBlock.FACING, Direction.getNearest(dx, 0, dz)).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    /** A roof step at (x, z), sloping up toward the middle; a slab at the corners, where two slopes meet. */
    private static BlockState hip(int x, int z) {
        if (Math.abs(x) == Math.abs(z)) return b(Blocks.PURPUR_SLAB);
        return Math.abs(x) > Math.abs(z) ? stair(Blocks.PURPUR_STAIRS, -Integer.signum(x), 0, false) : stair(Blocks.PURPUR_STAIRS, 0, -Integer.signum(z), false);
    }

    /** Sets a piece of trim one block out from the wall, only where the air is open: never into a strip's rock or a door's landing. */
    private void trim(int x, int y, int z, WaypostLayout plan, BlockState state) {
        if (!inClip(x, y, z) || landing(plan.lowerDoor(), 0, x, y, z) || landing(plan.upperDoor(), plan.upperSill() + 1, x, y, z)) return;
        if (level().getBlockState(at(x, y, z)).isAir()) set(x, y, z, state);
    }

    /** Whether (x, y, z) is on, or in the walking room over, the landing outside a door whose walkers stand at {@code feet}. */
    private static boolean landing(int[] out, int feet, int x, int y, int z) {
        int along = x * out[0] + z * out[1], across = Math.abs(x * out[1] + z * out[0]);
        return along >= 3 && across <= 1 && y >= feet - 1 && y <= feet + 2;
    }

    /** Everything that stands proud of the shaft: buttresses, string courses, lamp hoods, the lantern's corbels, eave and finials. */
    private void exterior(WaypostLayout plan) {
        int top = plan.lantern;
        // Pale End Stone Brick for what stands out of the dark shaft, so its lines show from afar; purpur for the roof.
        Block roofStairs = Blocks.PURPUR_STAIRS, paleStairs = Blocks.END_STONE_BRICK_STAIRS;
        // Buttresses at the corners, at the foot and again where the tower comes up through the upper strip.
        for (int base : new int[] {0, plan.upper})
            for (int sx = -1; sx <= 1; sx += 2)
                for (int sz = -1; sz <= 1; sz += 2) {
                    buttress(sx * 3, base, sz * 2, -sx, 0, plan);
                    buttress(sx * 2, base, sz * 3, 0, -sz, plan);
                }
        for (int[] s : SIDES)
            for (int a = -2; a <= 2; a++) {
                int x = s[0] * 3 + s[1] * a, z = s[1] * 3 + s[0] * a;
                // A corbelled course under each chiselled band, and the deeper one the lantern stands out on.
                for (int y = 4; y < top - 2; y += 6) trim(x, y, z, plan, stair(paleStairs, -s[0], -s[1], true));
                trim(x, top - 1, z, plan, stair(paleStairs, -s[0], -s[1], true));
                // The eave, sloping up to the roof.
                trim(x, top + 3, z, plan, stair(roofStairs, -s[0], -s[1], false));
            }
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                trim(sx * 3, top + 3, sz * 3, plan, b(Blocks.END_STONE_BRICK_WALL));
                trim(sx * 3, top + 4, sz * 3, plan, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            }
        // The lantern's openings are arched: a stair springing in from each post under the roof.
        for (int[] s : SIDES)
            for (int a = -1; a <= 1; a += 2)
                set(s[0] * 2 + s[1] * a, top + 2, s[1] * 2 + s[0] * a, stair(paleStairs, s[1] * a, s[0] * a, true));
        // The wall lamps are windows: a hood over each.
        for (int[] c : plan.lamps(io.github.rowena151.endoverhaul.config.WaypostConfig.lampEvery())) {
            int ox = Integer.signum(c[0]), oz = Integer.signum(c[2]);
            trim(ox * 3, c[1] + 1, oz * 3, plan, b(Blocks.END_STONE_BRICK_SLAB));
        }
    }

    /** A stepped buttress against a corner, three high on solid ground at {@code base}; none where the ground falls away. */
    private void buttress(int x, int base, int z, int inX, int inZ, WaypostLayout plan) {
        if (!inClip(x, base, z)) return;
        if (base == 0) foundation(x, -1, z, b(ModGround.COBBLED_VOID_SLATE.get()), 5);
        if (!level().getBlockState(at(x, base - 1, z)).isSolid()) return;
        for (int y = base; y < base + 2; y++) trim(x, y, z, plan, b(y == base ? ModEndStone.CHISELED_END_STONE_BRICKS.get() : Blocks.END_STONE_BRICKS));
        trim(x, base + 2, z, plan, stair(Blocks.END_STONE_BRICK_STAIRS, inX, inZ, false));
    }

    /** A door through the wall beside an edge cell, outward way {@code out}, its floor at y - 1, and a landing outside. */
    private void doorway(int[] out, int y) {
        int ax = out[1], az = out[0]; // across the door
        for (int dy = 0; dy <= 2; dy++) set(out[0] * 2, y + dy, out[1] * 2, b(Blocks.AIR));
        for (int d = 3; d <= 4; d++)
            for (int a = -1; a <= 1; a++) {
                int x = out[0] * d + ax * a, z = out[1] * d + az * a;
                set(x, y - 1, z, d == 3 && a == 0 ? b(ModGround.POLISHED_VOID_SLATE.get()) : b(ModGround.VOID_SLATE_TILES.get()));
                for (int dy = 0; dy <= 2; dy++) set(x, y + dy, z, b(Blocks.AIR));
            }
        // Dressed jambs and a chiselled head, and over the landing a hood with a soul lantern under it.
        for (int a = -1; a <= 1; a += 2)
            for (int dy = 0; dy <= 2; dy++) set(out[0] * 2 + ax * a, y + dy, out[1] * 2 + az * a, b(ModGround.POLISHED_VOID_SLATE.get()));
        set(out[0] * 2, y + 3, out[1] * 2, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        set(out[0] * 3, y + 3, out[1] * 3, b(ModGround.POLISHED_VOID_SLATE.get()));
        for (int a = -1; a <= 1; a += 2) set(out[0] * 3 + ax * a, y + 3, out[1] * 3 + az * a, stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), -ax * a, -az * a, false));
        set(out[0] * 3, y + 2, out[1] * 3, b(Blocks.SOUL_LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }
}
