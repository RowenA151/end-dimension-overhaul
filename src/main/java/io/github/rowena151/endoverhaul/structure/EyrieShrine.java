package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * The shrine round one of the Eyrie's chained Rift Gate halves (the ring every satellite links into), in two forms so
 * the ring reads as a calm landing with a hierarchy, not a crowd of arches ({@link EyrieLanding#grand} picks which):
 * <ul>
 * <li>grand: a 5x5 plinth of void slate with steps toward the satellite and the centre, and a purpur arch across it
 * facing the satellite, the half floating under the arch's void slate keystone with its chains hung from it, a
 * crest over it and lamps on the corners. One or two per Eyrie, framing the view out from the portal;</li>
 * <li>light: a 3x3 dais of void slate round a polished heart, and one slender void slate post beside it whose
 * bracketed arm reaches over the dais and holds the dark keystone the half hangs from, an End Rod at the arm's tip. Dark
 * and low, so the Spire and the portal stay the landing's landmarks.</li>
 * </ul>
 * No crying obsidian near a chained half (gates-say-what-they-are, 2026-12-19): it read as "crying obsidian opens it".
 * A Trial Key or the dragon's death frees the chains, as the gate's Jade line and right-click say. The chains hold only
 * this, the dragon's side (w3-portals): the satellite's half always carries a traveller here; this half sends nobody
 * back until the link is freed, and the Eyrie's own lit portal is the way home meanwhile.
 * Decoration only, built through a piece's setter (no level access); the caller places the gate (with its block
 * entity) at {@link #GATE_DY} and its chain column above it.
 */
public final class EyrieShrine {
    private EyrieShrine() {}

    /** Half-width of the shrine's plinth: 5x5, as the satellite shrine, so a ring of nine still fits round the Eyrie. */
    public static final int R = RiftShrine.R;
    /** Height of the floating gate over the shrine floor (one block of air under it). */
    public static final int GATE_DY = RiftShrine.GATE_DY;
    /** The keystone's height over the floor: the chain column hangs from it down to the gate. */
    public static final int ROOF = GATE_DY + io.github.rowena151.endoverhaul.rift.RiftGates.CHAIN_COLUMN + 1;
    /** Air cleared over the plinth: the columns, lintel and finial. */
    public static final int CLEAR = ROOF + 3;

    private static BlockState stairs(net.minecraft.world.level.block.Block b, Direction facing, boolean top) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(net.minecraft.world.level.block.Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    /** Builds the grand form (see {@link #build(EyriePortal.Setter, int, int, int, Direction, long, boolean)}). */
    public static void build(EyriePortal.Setter set, int cx, int y, int cz, Direction out, long salt) {
        build(set, cx, y, cz, out, salt, true);
    }

    /**
     * Whether the shrine of a form uses column (dx, dz) from its centre (its floor, post or arch): where its plinth
     * is founded and what the Eyrie Spire leaves open round it. The light form's footprint holds the post on both
     * sides, whichever its salt picks.
     */
    public static boolean footprint(int dx, int dz, Direction out, boolean grand) {
        if (Math.abs(dx) > R || Math.abs(dz) > R) return false;
        if (grand || Math.abs(dx) <= 1 && Math.abs(dz) <= 1) return true;
        return dx * out.getStepX() + dz * out.getStepZ() == 0; // the post's row, across the satellite's line
    }

    /**
     * Builds the shrine with its floor at (cx, y, cz); {@code out} is the side facing the half's satellite (away from
     * the Eyrie centre), {@code salt} picks the dressing (crest, lamps, chorus, the post's crown) and {@code grand} the form (the arch, or the light post).
     */
    public static void build(EyriePortal.Setter set, int cx, int y, int cz, Direction out, long salt, boolean grand) {
        if (!grand) {
            light(set, cx, y, cz, out, salt);
            return;
        }
        BlockState polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        BlockState tiles = ModGround.VOID_SLATE_TILES.get().defaultBlockState();
        BlockState bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        BlockState purpur = Blocks.PURPUR_BLOCK.defaultBlockState(), pillar = Blocks.PURPUR_PILLAR.defaultBlockState();
        BlockState carved = ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState(), brick = Blocks.END_STONE_BRICKS.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState rodUp = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        boolean stepped = Math.floorMod(salt, 3) == 2;
        Direction a = out.getClockWise();
        int ax = a.getStepX(), az = a.getStepZ(), ox = out.getStepX(), oz = out.getStepZ();
        // The plinth: tiles under the gate round a void slate brick heart, polished void slate round them, void slate
        // brick at the corners.
        for (int dx = -R; dx <= R; dx++)
            for (int dz = -R; dz <= R; dz++) {
                for (int dy = 1; dy <= CLEAR; dy++) set.set(cx + dx, y + dy, cz + dz, air);
                boolean inner = Math.abs(dx) <= 1 && Math.abs(dz) <= 1, corner = Math.abs(dx) == R && Math.abs(dz) == R;
                set.set(cx + dx, y, cz + dz, inner ? tiles : corner ? bricks : polished);
            }
        set.set(cx, y, cz, bricks);
        // Steps of void slate brick stairs toward the satellite and toward the centre.
        for (Direction d : new Direction[] {out, out.getOpposite()})
            for (int k = -1; k <= 1; k++)
                set.set(cx + d.getStepX() * R + ax * k, y, cz + d.getStepZ() * R + az * k, stairs(ModGround.VOID_SLATE_BRICK_STAIRS.get(), d.getOpposite(), false));
        // The arch across the plinth, facing the satellite: two purpur columns on void slate feet, springers, a lintel
        // with the void slate keystone the chains hang from.
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            int x = cx + ax * R * sgn, z = cz + az * R * sgn;
            set.set(x, y + 1, z, bricks);
            // the columns stand out of the pink lintel by their pale carved capitals and feet
            for (int dy = 2; dy < ROOF; dy++) set.set(x, y + dy, z, dy == 2 || dy == ROOF - 1 ? carved : pillar);
            set.set(x, y + ROOF, z, brick);
            Direction toward = sgn > 0 ? a : a.getOpposite();
            set.set(cx + ax * sgn, y + ROOF - 1, cz + az * sgn, stairs(Blocks.PURPUR_STAIRS, toward, true));
            set.set(cx + ax * sgn, y + ROOF, cz + az * sgn, purpur);
            // the crest: stairs stepping up from the capitals to the keystone's finial
            set.set(x, y + ROOF + 1, z, slab(Blocks.PURPUR_SLAB, false));
            set.set(cx + ax * sgn, y + ROOF + 1, cz + az * sgn, stepped ? stairs(Blocks.PURPUR_STAIRS, toward.getOpposite(), false) : slab(Blocks.PURPUR_SLAB, false));
            // hood moulds over the arch's faces
            for (int side = -1; side <= 1; side += 2)
                set.set(cx + ax * sgn + ox * side, y + ROOF, cz + az * sgn + oz * side, stairs(Blocks.PURPUR_STAIRS, side > 0 ? out.getOpposite() : out, true));
        }
        set.set(cx, y + ROOF, cz, bricks);
        for (int side = -1; side <= 1; side += 2)
            set.set(cx + ox * side, y + ROOF, cz + oz * side, stairs(Blocks.PURPUR_STAIRS, side > 0 ? out.getOpposite() : out, true));
        if (stepped) {
            set.set(cx, y + ROOF + 1, cz, purpur);
            set.set(cx, y + ROOF + 2, cz, Blocks.END_STONE_BRICK_WALL.defaultBlockState().setValue(WallBlock.UP, true));
            set.set(cx, y + ROOF + 3, cz, rodUp);
        } else {
            set.set(cx, y + ROOF + 1, cz, purpur);
            set.set(cx, y + ROOF + 2, cz, rodUp);
        }
        // Lamps on the satellite-side corners; on the centre side, chorus rooted in End Stone or a second pair of lamps.
        BlockState post = ModGround.VOID_SLATE_BRICK_WALL.get().defaultBlockState().setValue(WallBlock.UP, true)
                .setValue(WallBlock.NORTH_WALL, WallSide.NONE).setValue(WallBlock.SOUTH_WALL, WallSide.NONE)
                .setValue(WallBlock.EAST_WALL, WallSide.NONE).setValue(WallBlock.WEST_WALL, WallSide.NONE);
        BlockState plant = Blocks.CHORUS_PLANT.defaultBlockState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true);
        BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
        boolean chorus = ((salt >> 1) & 1) == 0;
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            int x = cx + ox * R + ax * R * sgn, z = cz + oz * R + az * R * sgn;
            set.set(x, y + 1, z, post);
            set.set(x, y + 2, z, rodUp);
            int ix = cx - ox * R + ax * R * sgn, iz = cz - oz * R + az * R * sgn;
            if (chorus && sgn > 0) {
                set.set(ix, y, iz, Blocks.END_STONE.defaultBlockState());
                set.set(ix, y + 1, iz, plant);
                set.set(ix, y + 2, iz, flower);
            } else if (!chorus) {
                set.set(ix, y + 1, iz, post);
                set.set(ix, y + 2, iz, rodUp);
            }
        }
    }

    /**
     * The light form: a 3x3 dais and a slender post on its clockwise side, its arm bracketed out over the dais to a
     * keystone of polished void slate, an End Rod at the arm's tip pointing on along it; the post's crown a lamp or a
     * purpur cap (salt).
     */
    private static void light(EyriePortal.Setter set, int cx, int y, int cz, Direction out, long salt) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState tiles = ModGround.VOID_SLATE_TILES.get().defaultBlockState();
        BlockState polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        BlockState bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        // Every post stands on the same hand (clockwise round the ring), so the arms sweep round it in one rhythm.
        Direction toPost = out.getClockWise();
        int px = toPost.getStepX(), pz = toPost.getStepZ();
        boolean lamp = ((salt >> 1) & 1) == 0, cornerBricks = ((salt >> 2) & 1) == 0;
        // The dais: tiles across the middle, polished void slate (or brick) on its corners, a polished heart.
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy < ROOF; dy++) set.set(cx + dx, y + dy, cz + dz, air);
                boolean corner = dx != 0 && dz != 0;
                set.set(cx + dx, y, cz + dz, corner ? cornerBricks ? bricks : polished : tiles);
            }
        set.set(cx, y, cz, polished);
        // The post: a brick footing and plinth, a void slate brick wall shaft, a brick head that carries the arm.
        int x = cx + px * R, z = cz + pz * R;
        set.set(x, y, z, bricks);
        set.set(x, y + 1, z, polished);
        BlockState shaft = ModGround.VOID_SLATE_BRICK_WALL.get().defaultBlockState().setValue(WallBlock.UP, true)
                .setValue(WallBlock.NORTH_WALL, WallSide.NONE).setValue(WallBlock.SOUTH_WALL, WallSide.NONE)
                .setValue(WallBlock.EAST_WALL, WallSide.NONE).setValue(WallBlock.WEST_WALL, WallSide.NONE);
        for (int dy = 2; dy < ROOF; dy++) set.set(x, y + dy, z, shaft);
        set.set(x, y + ROOF, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        set.set(x, y + ROOF + 1, z, lamp ? Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP) : slab(Blocks.PURPUR_SLAB, false));
        // The arm: a corbel under a slim beam, a dark keystone over the gate,
        // the End Rod at the tip.
        set.set(cx + px, y + ROOF - 1, cz + pz, stairs(ModGround.VOID_SLATE_BRICK_STAIRS.get(), toPost, true));
        set.set(cx + px, y + ROOF, cz + pz, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), true));
        set.set(cx, y + ROOF, cz, polished);
        set.set(cx - px, y + ROOF, cz - pz, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, toPost.getOpposite()));
        for (int k = -1; k <= 1; k++) set.set(cx + px * k, y + ROOF + 1, cz + pz * k, air);
    }

    /** The chain column from just over the gate up to the keystone. */
    public static BlockState chain() {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
    }
}
