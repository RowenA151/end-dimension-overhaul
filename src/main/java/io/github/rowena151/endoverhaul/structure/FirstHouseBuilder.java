package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.VillageConfig;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Builds the house shells of a First village for its {@link FirstWellPiece} (2026-12-22). Each is a real small house
 * that has fallen in from one back corner: a Void Slate footing, End Stone Brick walls with posts at the corners, a
 * framed doorway toward the well, windows, a steep Void Slate Tile roof between gables. The ruin is one bite out of that
 * corner, deeper the older the well, never holes scattered through a wall. Some still have a Teal Void Froglight in the
 * floor and a soul lantern by the door; the sculk round that light is where the First spent their XP. A worn street
 * runs from the well to each door. Every block comes from the piece's seeded rolls and its house's saved floor height,
 * so chunks agree in any order (C2ME safe).
 */
final class FirstHouseBuilder {
    private final FirstWellPiece piece;
    private final double ruin;
    private FirstHouse h;
    private int salt;
    /** The corner the house has fallen in from ({@code u}; it is always at the back), and how far the bite reaches. */
    private int fallen;
    private double bite;

    FirstHouseBuilder(FirstWellPiece piece) {
        this.piece = piece;
        this.ruin = piece.age() == FirstWellSites.Age.BORDER ? VillageConfig.ruinBorder() : VillageConfig.ruin();
    }

    void build(FirstWellPiece.Layout plan) {
        for (int i = 0; i < piece.houses().size(); i++) {
            h = piece.houses().get(i);
            salt = 20000 + i * 4000;
            fallen = piece.rand(salt) < 0.5 ? -h.kind().half : h.kind().half;
            // from nothing up to the whole depth of the house; the lodge has lost most of its roof
            bite = ruin <= 0 ? -9 : (1.2 + ruin * (h.kind().depth + h.kind().half) * 0.72) * (h.kind() == FirstHouse.Kind.LODGE ? 1.25 : 1) + (piece.rand(salt + 1) - 0.5);
            boolean lit = i == 0 || piece.rand(salt + 2) < VillageConfig.litShare();
            ground();
            walls();
            if (h.kind().roof) roof();
            else battlements();
            doorway(lit);
            inside(lit);
            rubble();
            street(plan, i);
        }
    }

    // ---- the frame of one house ----

    private void set(int u, int y, int v, BlockState s) {
        piece.set(h.cellX(u, v), h.y() + y, h.cellZ(u, v), s);
    }

    private double roll(int k, int u, int y, int v) {
        return piece.rand(salt + 100 + k * 577 + (u + 5) * 131 + (y + 2) * 17 + (v + 2) * 3);
    }

    private Direction front() {
        return Direction.fromDelta(h.dx(), 0, h.dz());
    }

    /** The way +u runs. */
    private Direction side() {
        return Direction.fromDelta(-h.dz(), 0, h.dx());
    }

    /** How far inside the fallen corner's bite a cell is: over 0 is gone, and the more the deeper. */
    private double gone(double u, double v) {
        return bite - Math.hypot(u - fallen, v - (h.kind().depth - 1));
    }

    /** How high the wall still stands at a wall cell. */
    private int standing(int u, int v) {
        int walls = h.kind().walls;
        double g = gone(u, v) + (roll(1, u, 0, v) - 0.5) * 0.9;
        int left = g <= 0 ? walls : walls - (int) Math.ceil(g * walls / (h.kind().roof ? 3.4 : 4.6));
        if (v == 0 && Math.abs(u) <= 1) return Math.max(left, 3); // the doorway always stands
        return Math.max(Math.abs(u) == h.kind().half && (v == 0 || v == h.kind().depth - 1) ? 2 : 1, left); // and a stump of every post
    }

    private BlockState brick(int u, int y, int v) {
        double r = roll(2, u, y, v);
        if (y == 1) return (r < 0.35 ? ModGround.COBBLED_VOID_SLATE : ModGround.VOID_SLATE_BRICKS).get().defaultBlockState();
        return r < 0.28 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState()
                : r < 0.4 ? ModEndStone.MOSSY_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
    }

    private BlockState post() {
        return h.kind() == FirstHouse.Kind.HALL || h.kind() == FirstHouse.Kind.LODGE ? Blocks.PURPUR_PILLAR.defaultBlockState()
                : ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
    }

    private static BlockState slab(net.minecraft.world.level.block.Block b) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    /** The floor on its footing, and the room over it cleared of whatever hill it is dug into. */
    private void ground() {
        int half = h.kind().half, d = h.kind().depth, up = h.kind().walls + half + 2;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int u = -half - 1; u <= half + 1; u++)
            for (int v = -2; v <= d; v++) {
                boolean in = Math.abs(u) <= half && v >= 0 && v < d, step = v == -1 && Math.abs(u) <= 1;
                if (in || step) {
                    piece.foundation(h.cellX(u, v), h.y() - 1, h.cellZ(u, v), Blocks.END_STONE.defaultBlockState(), 10);
                    double r = roll(3, u, 0, v);
                    set(u, 0, v, step ? (u == 0 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState() : ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState())
                            : gone(u, v) > 1.5 && r < 0.6 ? ModLith.WORN_END_STONE.get().defaultBlockState()
                            : r < 0.5 ? ModGround.VOID_SLATE_TILES.get().defaultBlockState() : r < 0.8 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState()
                            : ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
                }
                // the eaves' ring and the way to the door are cleared from head height or the step up, the house from its floor
                for (int y = in || v < 0 && Math.abs(u) <= 1 ? 1 : 3; y <= up; y++) set(u, y, v, air);
            }
    }

    private void walls() {
        int half = h.kind().half, d = h.kind().depth, walls = h.kind().walls;
        for (int u = -half; u <= half; u++)
            for (int v = 0; v < d; v++) {
                if (Math.abs(u) != half && v != 0 && v != d - 1) continue;
                boolean corner = Math.abs(u) == half && (v == 0 || v == d - 1);
                int top = standing(u, v);
                for (int y = 1; y <= top; y++) set(u, y, v, corner ? post() : brick(u, y, v));
                // a broken course ends in a slab here and there, not a clean step
                if (top < walls && roll(4, u, 0, v) < 0.45) set(u, top + 1, v, corner ? slab(Blocks.PURPUR_SLAB) : slab(Blocks.END_STONE_BRICK_SLAB));
            }
        // Windows: one in each side wall, a pair by the hall's door, and the tower's upper room looks out every way.
        int mid = d / 2;
        window(-half, 2, mid, false);
        window(half, 2, mid, false);
        if (half == 3) {
            window(-2, 2, 0, true);
            window(2, 2, 0, true);
        }
        window(0, 2, d - 1, true);
        if (h.kind() == FirstHouse.Kind.TOWER) {
            window(0, 6, 0, true);
            window(0, 6, d - 1, true);
            window(-half, 6, mid, false);
            window(half, 6, mid, false);
        }
    }

    /** A window in a standing wall: cyan glass in the better kept ones, an empty hole in the rest. */
    private void window(int u, int y, int v, boolean across) {
        if (standing(u, v) <= y) return;
        BlockState s = Blocks.AIR.defaultBlockState();
        if (gone(u, v) < -1.5 && roll(5, u, y, v) < 0.6) {
            Direction a = across ? side() : front();
            s = Blocks.CYAN_STAINED_GLASS_PANE.defaultBlockState();
            for (Direction w : new Direction[] {a, a.getOpposite()}) s = s.setValue(face(w), true);
        }
        set(u, y, v, s);
    }

    private static net.minecraft.world.level.block.state.properties.BooleanProperty face(Direction d) {
        return switch (d) {
            case NORTH -> CrossCollisionBlock.NORTH;
            case SOUTH -> CrossCollisionBlock.SOUTH;
            case WEST -> CrossCollisionBlock.WEST;
            default -> CrossCollisionBlock.EAST;
        };
    }

    /** A steep roof with its ridge from door to back, a block of eaves all round, gables under its ends. */
    private void roof() {
        int half = h.kind().half, d = h.kind().depth, walls = h.kind().walls;
        BlockState tiles = ModGround.VOID_SLATE_TILES.get().defaultBlockState();
        for (int v = -1; v <= d; v++)
            for (int u = -half - 1; u <= half + 1; u++) {
                double g = gone(u, Math.max(0, Math.min(d - 1, v))) + (roll(6, u, 0, v) - 0.5) * 0.8;
                if (g > -0.2) continue; // the roof goes a little before the wall under it
                int y = walls + half + 1 - Math.abs(u);
                if (u == 0) {
                    set(0, y - 1, v, tiles);
                    set(0, y, v, slab(ModGround.VOID_SLATE_TILE_SLAB.get()));
                } else {
                    Direction in = u > 0 ? side().getOpposite() : side();
                    set(u, y, v, ModGround.VOID_SLATE_TILE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, in));
                    // the underside of the eaves and of the gable ends, so the roof has thickness from below
                    if (v == -1 || v == d) set(u, y - 1, v, ModGround.VOID_SLATE_TILE_STAIRS.get().defaultBlockState()
                            .setValue(StairBlock.FACING, in.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
                }
            }
        for (int v : new int[] {0, d - 1})
            for (int u = -half + 1; u <= half - 1; u++)
                for (int y = walls + 1; y <= walls + half - Math.abs(u); y++) {
                    if (gone(u, v) + (y - walls) * 0.5 + (roll(7, u, y, v) - 0.5) * 0.6 > 0) continue;
                    boolean light = u == 0 && y == walls + 1 && half == 3;
                    set(u, y, v, light ? Blocks.AIR.defaultBlockState() : (roll(8, u, y, v) < 0.35 ? ModCities.CRUMBLED_PURPUR.get() : Blocks.PURPUR_BLOCK).defaultBlockState());
                }
        // The tie beam the roof sat on, still across the house a third of the way in.
        int v = 2;
        if (gone(0, v) < 0.5) for (int u = -half + 1; u <= half - 1; u++)
            set(u, walls + 1, v, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side().getAxis()));
    }

    /** The tower's broken head: a ledge of its upper floor left round the walls, and a few merlons. */
    private void battlements() {
        int half = h.kind().half, d = h.kind().depth, walls = h.kind().walls;
        for (int u = -half + 1; u <= half - 1; u++)
            for (int v = 1; v <= d - 2; v++) {
                boolean stair = u == -fallen / 2 && v == 1; // the hatch the ladder came up through
                if (stair || gone(u, v) + (roll(9, u, 4, v) - 0.5) > -0.4) continue;
                set(u, 4, v, ModGround.VOID_SLATE_TILES.get().defaultBlockState());
            }
        for (int u = -half; u <= half; u++)
            for (int v = 0; v < d; v++) {
                if (Math.abs(u) != half && v != 0 && v != d - 1 || standing(u, v) < walls) continue;
                if (((u + half) & 1) == 0 && (v & 1) == 0) set(u, walls + 1, v, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
            }
    }

    /** The doorway: a Void Slate frame round an open door, a hood over it, a lantern under the hood of a lit house. */
    private void doorway(boolean lit) {
        BlockState frame = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        for (int y = 1; y <= 2; y++) {
            set(-1, y, 0, frame);
            set(1, y, 0, frame);
            set(0, y, 0, Blocks.AIR.defaultBlockState());
        }
        for (int u = -1; u <= 1; u++) {
            set(u, 3, 0, u == 0 ? ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState() : frame);
            set(u, 3, -1, ModGround.VOID_SLATE_TILE_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        if (lit) set(fallen > 0 ? -1 : 1, 2, -1, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** What is left inside: the light sunk in the floor and the sculk round it, a bale of chorus and a seat by the wall that stands. */
    private void inside(boolean lit) {
        int half = h.kind().half, d = h.kind().depth, keep = fallen > 0 ? -half + 1 : half - 1, mid = d / 2;
        if (lit) set(0, 0, mid, ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState());
        for (int u = -half + 1; u <= half - 1; u++)
            for (int v = 1; v <= d - 2; v++) {
                double far = Math.hypot(u, v - mid);
                if (far == 0 || far > 2.3 || roll(10, u, 0, v) >= VillageConfig.sculk() * (far < 1.5 ? 1.5 : 0.8)) continue;
                if (roll(11, u, 0, v) < 0.6) set(u, 0, v, Blocks.SCULK.defaultBlockState());
                else if (u != keep) set(u, 1, v, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
            }
        set(keep, 1, d - 2, io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_BALE.get().defaultBlockState());
        Direction toWall = keep > 0 ? side() : side().getOpposite();
        set(keep, 1, 1, ModGround.POLISHED_VOID_SLATE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, toWall));
        if (half == 3) set(keep, 1, 2, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get()));
    }

    /** What came down: heaps of the walls and tiles of the roof, thickest at the fallen corner, inside and out. */
    private void rubble() {
        int d = h.kind().depth, n = (int) Math.round(ruin * 14);
        for (int i = 0; i < n; i++) {
            double a = piece.rand(salt + 40 + i) * Math.PI * 2, r = piece.rand(salt + 60 + i) * 2.8;
            int u = (int) Math.round(fallen + Math.cos(a) * r), v = (int) Math.round(d - 1 + Math.sin(a) * r);
            int x = h.cellX(u, v), z = h.cellZ(u, v), top = piece.surface(x, z);
            if (top < -100 || top > h.y() + 1 || !piece.inClip(x, top + 1, z) || !piece.level().getBlockState(piece.at(x, top + 1, z)).isAir()) continue;
            double k = piece.rand(salt + 80 + i);
            piece.set(x, top + 1, z, k < 0.3 ? slab(ModGround.VOID_SLATE_TILE_SLAB.get()) : k < 0.55 ? slab(Blocks.END_STONE_BRICK_SLAB)
                    : k < 0.75 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
        }
    }

    // ---- the street ----

    /** How far a street {@code len} long is off the straight line at {@code s}: it bends a little, bows out by {@code bow} and comes in straight. */
    private static double sway(double s, double len, int i, double bow) {
        return Math.sin(s * 0.55 + i * 2) * 0.7 * Math.min(1, (len - s) / 3) + bow * Math.sin(Math.PI * Math.max(0, Math.min(1, (s - 3.2) / (len - 3.2))));
    }

    /** The smallest bow, to either side, that takes the street round what the court holds: from the layout alone, so every chunk agrees. */
    private double bow(FirstWellPiece.Layout plan, int i, double ux, double uz, double len) {
        double best = 0;
        int least = Integer.MAX_VALUE;
        for (int k = 0; k <= 2 * MAX_BOW && least > 0; k++) {
            double bow = (k + 1) / 2 * (k % 2 == 0 ? 1 : -1);
            int hit = 0;
            for (double s = 3.2; s <= len + 0.4; s += 0.2) {
                double sway = sway(s, len, i, bow);
                if (kept(plan, (int) Math.round(ux * s - uz * sway), (int) Math.round(uz * s + ux * sway), 0)) hit++;
            }
            if (hit < least) {
                least = hit;
                best = bow;
            }
        }
        return best;
    }

    /** Most blocks a street bows out: enough to round the crop patch's 5x5. */
    private static final int MAX_BOW = 6;

    /** A worn street two stones wide from the well's rim to the door, round the court's own things, and the lamp posts beside it. */
    private void street(FirstWellPiece.Layout plan, int i) {
        double tx = h.x() + h.dx() * 2, tz = h.z() + h.dz() * 2, len = Math.hypot(tx, tz), ux = tx / len, uz = tz / len, bow = bow(plan, i, ux, uz, len);
        // The slate line first, each stone sharing a side with the last so it reads as one path, then what is trodden beside it.
        for (int pass = 0; pass < 2; pass++) {
            int px = Integer.MIN_VALUE, pz = 0;
            for (double s = 3.2; s <= len + 0.4; s += 0.2) {
                double sway = sway(s, len, i, bow);
                int x = (int) Math.round(ux * s - uz * sway), z = (int) Math.round(uz * s + ux * sway);
                if (pass == 1) {
                    for (int w = -1; w <= 1; w += 2) {
                        int a = (int) Math.round(ux * s - uz * (sway + w)), b = (int) Math.round(uz * s + ux * (sway + w));
                        if (!kept(plan, a, b, 0) && piece.rand(salt + 3000 + a * 61 + b) >= 0.2) stone(a, b, false);
                    }
                    continue;
                }
                if (px != Integer.MIN_VALUE && x != px && z != pz && !kept(plan, x, pz, 0)) stone(x, pz, true);
                if (!kept(plan, x, z, 0) && piece.rand(salt + 3000 + x * 61 + z) >= 0.03) stone(x, z, true);
                px = x;
                pz = z;
            }
        }
        int lamps = VillageConfig.streetLamps();
        for (int k = 0; k < lamps; k++) {
            double s = 6 + (len - 7.5) * (k + 0.75) / lamps, off = sway(s, len, i, bow) + ((k + i & 1) == 0 ? 2.2 : -2.2);
            int x = (int) Math.round(ux * s - uz * off), z = (int) Math.round(uz * s + ux * off), top = piece.surface(x, z);
            if (top < -100 || kept(plan, x, z, 1)) continue;
            piece.clearAbove(x, top, z, 5);
            if (!piece.level().getBlockState(piece.at(x, top + 1, z)).isAir()) continue;
            piece.set(x, top + 1, z, ModGround.POLISHED_VOID_SLATE_WALL.get().defaultBlockState());
            piece.set(x, top + 2, z, ModGround.POLISHED_VOID_SLATE_WALL.get().defaultBlockState());
            piece.set(x, top + 3, z, Blocks.SOUL_LANTERN.defaultBlockState());
        }
    }

    /** Whether the court already uses the column, or one within {@code near} of it. */
    private boolean kept(FirstWellPiece.Layout plan, int x, int z, int near) {
        if (plan.patch() != null && Math.abs(x - plan.patch()[0]) <= 2 + near && Math.abs(z - plan.patch()[1]) <= 2 + near) return true;
        for (var list : java.util.List.of(plan.cairns(), plan.fragments(), plan.markers(), plan.columns(), plan.tears()))
            for (int[] c : list) if (Math.abs(c[0] - x) <= near && Math.abs(c[1] - z) <= near) return true;
        return false;
    }

    /** One stone of the street: a slate line down its middle, trodden End Stone Bricks beside it. */
    private void stone(int x, int z, boolean middle) {
        int top = piece.surface(x, z);
        if (top < -100) return;
        BlockState on = piece.level().getBlockState(piece.at(x, top, z)), over = piece.level().getBlockState(piece.at(x, top + 1, z));
        // The slate line runs on over the court's own worn paving and sculk, so the street never breaks off part way; what is beside it stops there.
        if (!on.is(ModGround.END_GROUND) && (!middle || on.is(Blocks.OBSIDIAN))) return;
        if (!over.isAir()) {
            if (!middle || !over.is(Blocks.SCULK_VEIN)) return;
            piece.set(x, top + 1, z, Blocks.AIR.defaultBlockState());
        }
        double r = piece.rand(salt + 3500 + x * 61 + z);
        piece.set(x, top, z, middle ? (r < 0.6 ? ModGround.COBBLED_VOID_SLATE : ModGround.VOID_SLATE_BRICKS).get().defaultBlockState()
                : r < 0.5 ? Blocks.END_STONE_BRICKS.defaultBlockState() : r < 0.8 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState()
                : ModLith.WORN_END_STONE.get().defaultBlockState());
    }
}
