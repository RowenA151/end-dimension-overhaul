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
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A Waypost (Ribbons landmark, change plan Dec 21): a 5×5 Void Slate Brick tower standing on the lower strip where an
 * upper strip crosses over it, Cracked End Stone Brick corners and a Chiseled band every six blocks. Inside, a stair of
 * End Stone Brick winds round a middle column lit by Pale Void Froglights, a Teal one in the wall at every turn (they show
 * outside as lit windows up the tower), from the bottom door, through a door onto
 * the upper strip, to the lantern: an open cupola (corner posts, a slab sill) holding an End Respawn Anchor the tower keeps unbreakable, soul lanterns hung round it, roofed with
 * a Pale Void Froglight lamp and an End Rod. A rod juts from under the lantern toward the nearest First well. The plan is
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
        int top = new WaypostLayout(0, upper, lift).lantern + 6;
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
        BlockState wall = b(ModGround.VOID_SLATE_BRICKS.get()), corner = b(ModEndStone.CRACKED_END_STONE_BRICKS.get()),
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
                    else if (Math.abs(x) == 2 && Math.abs(z) == 2) set(x, y, z, corner);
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
                for (int y = top; y <= top + 2; y++) set(x, y, z, post ? wall : y == top && ring ? b(ModGround.VOID_SLATE_BRICK_SLAB.get()).setValue(SlabBlock.TYPE, SlabType.BOTTOM) : air);
                set(x, top + 3, z, ring ? b(ModGround.VOID_SLATE_BRICK_SLAB.get()).setValue(SlabBlock.TYPE, SlabType.BOTTOM) : polished);
                for (int y = top + 4; y <= top + 6; y++) if (x != 0 || z != 0) set(x, y, z, air);
            }
        set(0, top - 1, 0, polished);
        set(0, top, 0, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.FIXED, true));
        // The anchor's own light: a froglight in the ceiling over it, and a soul lantern hung in each corner of the room.
        set(0, top + 3, 0, b(ModTearPond.TEAL_FROGLIGHT.get()));
        for (int x = -1; x <= 1; x += 2)
            for (int z = -1; z <= 1; z += 2) set(x, top + 2, z, b(Blocks.SOUL_LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        set(0, top + 4, 0, lamp);
        set(0, top + 5, 0, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        // The rod toward the nearest First well, jutting from the band under the lantern.
        int[] p = pointer();
        if (p != null) set(p[0] * 3, top - 1, p[1] * 3, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.getNearest(p[0], 0, p[1])));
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
    }
}
