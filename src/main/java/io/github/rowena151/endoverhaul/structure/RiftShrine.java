package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The small shrine world gen sets around a Rift Gate half (T8): decoration only, the gate floating one block over its
 * centre like a crystal, shelf crystals budding on the floor beneath it as if drawn to it. On a 5x5 of void slate
 * (tiles under the gate, a polished ring, a brick rim with purpur corners), one of three forms by the salt:
 * <ul>
 * <li>a canopy: four purpur columns carrying a stepped void slate roof, open at its middle under a void slate
 * keystone;</li>
 * <li>an arcade: two arches across one axis on brick piers, end rods on their keystones, chorus on the open sides;</li>
 * <li>a ring: low corner piers with end rods (the first shrine's form), a curb of stairs and crystals round the floor,
 * purpur steps on two sides and a little chorus on the others.</li>
 * </ul>
 * Built through a piece's setter, so it is safe in structure post-processing (no level access); the caller places the
 * gate (with its block entity) at {@link #GATE_DY} (a satellite's half hangs no chains: it is open out to the Eyrie,
 * w3-portals). Everything stays inside the 5x5 and below
 * {@link #CLEAR} + 1, the room the Eyrie Spire leaves round its halves.
 */
public final class RiftShrine {
    private RiftShrine() {}

    /** Half-width of the shrine (5x5). */
    public static final int R = 2;
    /** Height of the floating gate over the shrine floor (one block of air under it). */
    public static final int GATE_DY = 2;
    /** Air cleared over the floor, enough for the canopy and the column over the gate. */
    public static final int CLEAR = 6;
    public static final int CANOPY = 0, ARCADE = 1, RING = 2, FORMS = 3;

    /** The form of the shrine built with {@code salt}. */
    public static int form(long salt) {
        return (int) Math.floorMod(salt >> 2, (long) FORMS);
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState stairs(Block block, Direction facing, Half half) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
    }

    private static BlockState slab(Block block, SlabType type) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, type);
    }

    /** The direction from (dx, dz) toward the shrine's middle line nearest it (dx or dz zero), for a corner the x side. */
    private static Direction outward(int dx, int dz) {
        if (Math.abs(dx) >= Math.abs(dz)) return dx > 0 ? Direction.EAST : Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** Builds the shrine with its floor at (cx, y, cz); {@code salt} picks its form and which sides get the steps and the chorus. */
    public static void build(EyriePortal.Setter set, int cx, int y, int cz, long salt) {
        BlockState slate = b(ModGround.POLISHED_VOID_SLATE.get()), tiles = b(ModGround.VOID_SLATE_TILES.get()),
                bricks = b(ModGround.VOID_SLATE_BRICKS.get()), wall = b(ModGround.VOID_SLATE_BRICK_WALL.get()),
                purpur = b(Blocks.PURPUR_BLOCK), air = b(Blocks.AIR);
        BlockState rod = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        int form = form(salt);
        for (int dx = -R; dx <= R; dx++)
            for (int dz = -R; dz <= R; dz++) {
                boolean corner = Math.abs(dx) == R && Math.abs(dz) == R, edge = Math.abs(dx) == R || Math.abs(dz) == R;
                BlockState floor = corner ? purpur : edge ? bricks : (dx == 0 || dz == 0) ? tiles : slate;
                set.set(cx + dx, y, cz + dz, floor);
                for (int dy = 1; dy <= CLEAR; dy++) set.set(cx + dx, y + dy, cz + dz, air);
            }
        // Crystals budding toward the gate from the floor round its foot.
        for (Direction d : Direction.Plane.HORIZONTAL)
            set.set(cx + d.getStepX(), y + 1, cz + d.getStepZ(), (((salt >> 4) + d.get2DDataValue()) % 2 == 0
                    ? ModShelf.SMALL_SHELF_CRYSTAL_BUD.get() : ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get()).defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, Direction.UP));
        boolean stepsOnX = (salt & 1) == 0;
        switch (form) {
            case CANOPY -> {
                // Purpur columns on brick bases, capitals, then a roof stepping in to a keystone over the gate.
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sz = -1; sz <= 1; sz += 2) {
                        int x = cx + sx * R, z = cz + sz * R;
                        set.set(x, y + 1, z, bricks);
                        set.set(x, y + 2, z, b(Blocks.PURPUR_PILLAR));
                        set.set(x, y + 3, z, b(Blocks.PURPUR_PILLAR));
                    }
                for (int dx = -R; dx <= R; dx++)
                    for (int dz = -R; dz <= R; dz++) {
                        boolean edge = Math.abs(dx) == R || Math.abs(dz) == R, corner = Math.abs(dx) == R && Math.abs(dz) == R;
                        if (corner) set.set(cx + dx, y + 4, cz + dz, bricks);
                        else if (edge) set.set(cx + dx, y + 4, cz + dz, stairs(ModGround.VOID_SLATE_BRICK_STAIRS.get(), outward(dx, dz).getOpposite(), Half.BOTTOM));
                        else if (dx != 0 || dz != 0) set.set(cx + dx, y + 5, cz + dz, Math.abs(dx) == 1 && Math.abs(dz) == 1
                                ? slab(ModGround.VOID_SLATE_TILE_SLAB.get(), SlabType.BOTTOM)
                                : stairs(ModGround.VOID_SLATE_TILE_STAIRS.get(), outward(dx, dz).getOpposite(), Half.BOTTOM));
                    }
                // Under the edge stairs, a lintel of upside-down stairs between the columns.
                for (int i = -1; i <= 1; i++)
                    for (int s = -R; s <= R; s += 2 * R) {
                        set.set(cx + i, y + 3, cz + s, stairs(ModGround.VOID_SLATE_BRICK_STAIRS.get(), s > 0 ? Direction.NORTH : Direction.SOUTH, Half.TOP));
                        set.set(cx + s, y + 3, cz + i, stairs(ModGround.VOID_SLATE_BRICK_STAIRS.get(), s > 0 ? Direction.WEST : Direction.EAST, Half.TOP));
                    }
                // The keystone over the gate: void slate, never crying obsidian, so nothing reads as "crying obsidian opens it".
                set.set(cx, y + 6, cz, bricks);
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sz = -1; sz <= 1; sz += 2) set.set(cx + sx * R, y + 5, cz + sz * R, rod);
            }
            case ARCADE -> {
                // Two arches over the open axis's ends: brick piers, upside-down stairs springing in, a purpur keystone.
                for (int s = -R; s <= R; s += 2 * R)
                    for (int i = -R; i <= R; i++) {
                        int x = stepsOnX ? cx + i : cx + s, z = stepsOnX ? cz + s : cz + i;
                        Direction toMid = stepsOnX ? (i > 0 ? Direction.WEST : Direction.EAST) : (i > 0 ? Direction.NORTH : Direction.SOUTH);
                        if (Math.abs(i) == R) {
                            set.set(x, y + 1, z, bricks);
                            set.set(x, y + 2, z, wall);
                            set.set(x, y + 3, z, bricks);
                            set.set(x, y + 4, z, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), SlabType.BOTTOM));
                        } else if (Math.abs(i) == 1) {
                            set.set(x, y + 3, z, stairs(ModGround.VOID_SLATE_BRICK_STAIRS.get(), toMid.getOpposite(), Half.TOP));
                            set.set(x, y + 4, z, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), SlabType.BOTTOM));
                        } else {
                            set.set(x, y + 3, z, purpur);
                            set.set(x, y + 4, z, rod);
                        }
                    }
                // The arches stay a clear two-high way in (their middles are the z ends when stepsOnX); chorus grows on the
                // open sides between the piers.
                steps(set, cx, y, cz, stepsOnX, salt, true);
            }
            default -> {
                // Low corner piers with End Rods, a curb of stairs between them.
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sz = -1; sz <= 1; sz += 2) {
                        set.set(cx + sx * R, y + 1, cz + sz * R, bricks);
                        set.set(cx + sx * R, y + 2, cz + sz * R, wall);
                        set.set(cx + sx * R, y + 3, cz + sz * R, rod);
                    }
                for (int i = -1; i <= 1; i += 2)
                    for (int s = -R; s <= R; s += 2 * R) {
                        set.set(cx + i, y + 1, cz + s, stairs(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), s > 0 ? Direction.NORTH : Direction.SOUTH, Half.BOTTOM));
                        set.set(cx + s, y + 1, cz + i, stairs(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), s > 0 ? Direction.WEST : Direction.EAST, Half.BOTTOM));
                    }
                steps(set, cx, y, cz, stepsOnX, salt, false);
                steps(set, cx, y, cz, !stepsOnX, salt, true);
            }
        }
    }

    /** Side middles on one axis: purpur steps (on {@code onX}'s ends), or chorus rooted in End Stone set into the floor. */
    private static void steps(EyriePortal.Setter set, int cx, int y, int cz, boolean onX, long salt, boolean chorus) {
        BlockState step = Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState plant = Blocks.CHORUS_PLANT.defaultBlockState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true);
        BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
        for (int s = -1; s <= 1; s += 2) {
            int x = cx + (onX ? s * R : 0), z = cz + (onX ? 0 : s * R);
            if (!chorus) {
                set.set(x, y + 1, z, step);
                continue;
            }
            set.set(x, y, z, Blocks.END_STONE.defaultBlockState());
            boolean tall = ((salt >> 1) & 1) == (s > 0 ? 1 : 0);
            if (tall) {
                set.set(x, y + 1, z, plant);
                set.set(x, y + 2, z, flower);
            } else set.set(x, y + 1, z, flower);
        }
    }
}
