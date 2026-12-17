package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The buildings of a First village (see {@link FirstVillagePiece}), each in its plot's local frame: f outward from the
 * well (the door is at f = -2, s = 0, facing the well), s to the side, y relative to the well's surface with {@code g}
 * the first air at the door. A role's house is one of {@link #SHELLS} shells, furnished for its role; the Wayfinder has
 * a waystone instead; the diagonal camps are small and open; a gateway stands across the way in.
 * <p>
 * The smoke test holds every house to the surface (door at f -2, sill solid, floor solid with four blocks of air over
 * the plot's centre, a foundation under the back) and to its role's mark: crying obsidian for the Mender, a
 * pearlescent froglight for the Gatherer, an end stone brick slab for a bare shelter, an end rod for the Wayfinder.
 */
final class VillagePlots {
    private VillagePlots() {}

    static final int HALL = 0, LEAN_TO = 1, ROUND = 2, SHELLS = 3;
    static final int TENT = 0, GLOW_PIT = 1, CAIRN = 2, FALLEN = 3, ALCOVE = 4, CAMPS = 5;
    static final int GARDEN = 0, STORE = 1, SHRINE = 2, WORKYARD = 3, YARDS = 4, HUT = 4;

    // ---- palette ----

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState stairs(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static BlockState stairsTop(Block block, Direction facing) {
        return stairs(block, facing).setValue(StairBlock.HALF, Half.TOP);
    }

    private static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState rod(Direction facing) {
        return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, facing);
    }

    private static BlockState cluster(Block block, Direction facing) {
        return block.defaultBlockState().setValue(AmethystClusterBlock.FACING, facing);
    }

    private static BlockState pillar(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static final BlockState VEIN = Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true);

    /** A wall block: end stone bricks patched with purpur (some crumbled), Worn End Stone and raw end stone, darker low down. */
    private static BlockState wall(FirstVillagePiece.Plot p, int f, int y, int s) {
        double r = p.rand(f, y, s);
        if (y == p.g) return r < 0.5 ? b(ModGround.VOID_SLATE_BRICKS.get()) : r < 0.8 ? b(Blocks.END_STONE_BRICKS) : b(ModLith.WORN_END_STONE.get());
        return r < 0.6 ? b(Blocks.END_STONE_BRICKS) : r < 0.75 ? b(Blocks.PURPUR_BLOCK) : r < 0.85 ? b(ModLith.WORN_END_STONE.get())
                : r < 0.9 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.END_STONE);
    }

    /** A floor block: mostly Worn End Stone (the First's feet wear it), with purpur and bricks. */
    private static BlockState floor(FirstVillagePiece.Plot p, int f, int s) {
        double r = p.rand(f, -7, s);
        return r < 0.55 ? b(ModLith.WORN_END_STONE.get()) : r < 0.75 ? b(Blocks.PURPUR_BLOCK) : r < 0.92 ? b(Blocks.END_STONE_BRICKS) : b(Blocks.END_STONE);
    }

    /** The plinth course: void slate bricks, some polished. */
    private static BlockState plinth(FirstVillagePiece.Plot p, int f, int s) {
        return p.rand(f, -9, s) < 0.75 ? b(ModGround.VOID_SLATE_BRICKS.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
    }

    /** A roof stair: purpur low down, end stone bricks higher, a crumbled one here and there. */
    private static BlockState roofStair(FirstVillagePiece.Plot p, int f, int y, int s, int row, Direction facing) {
        double r = p.rand(f, y + 40, s);
        if (row <= 1) return stairs(r < 0.06 ? ModCities.CRUMBLED_PURPUR_STAIRS.get() : Blocks.PURPUR_STAIRS, facing);
        return stairs(r < 0.06 ? ModCities.CRUMBLED_PURPUR_STAIRS.get() : Blocks.END_STONE_BRICK_STAIRS, facing);
    }

    // ---- houses ----

    /**
     * A role's house on plot {@code p}: the shell, then the role's furnishing. {@code roll} picks among a role's variants;
     * {@code porch} gives a hall its deep front gable (villages saved before it keep the flat one).
     */
    static void house(FirstVillagePiece.Plot p, int role, int shell, double roll, boolean porch) {
        int g = p.g;
        BlockState air = b(Blocks.AIR);
        // Clear the plot and its eaves, then lay foundations and the floor.
        for (int f = -2; f <= 4; f++)
            for (int s = -4; s <= 4; s++) p.fill(f, g, s, f, g + 9, s, air);
        for (int f = -2; f <= 3; f++)
            for (int s = -3; s <= 3; s++) {
                if (shell == ROUND && Math.hypot(f - 0.5, s) > 3.25) continue;
                boolean edge = shell == ROUND ? Math.hypot(f - 0.5, s) > 2.25 : f == -2 || f == 3 || Math.abs(s) == 3;
                p.foundation(f, g - 2, s, p.rand(f, -11, s) < 0.6 ? b(Blocks.END_STONE) : b(ModGround.COBBLED_VOID_SLATE.get()));
                p.set(f, g - 1, s, edge ? plinth(p, f, s) : floor(p, f, s));
            }
        p.set(0, g - 1, 0, b(Blocks.AMETHYST_BLOCK));
        // The way in: no door, the sill level with the ground outside, a step where the ground falls away.
        p.foundation(-3, g - 1, 0, b(Blocks.END_STONE_BRICKS));
        p.fill(-3, g, 0, -3, g + 2, 0, air);
        switch (shell) {
            case LEAN_TO -> leanTo(p);
            case ROUND -> round(p);
            default -> hall(p, porch);
        }
        // Over the doorway, always: a slab lintel (a bare shelter's mark) and the opening itself.
        p.fill(-2, g, 0, -2, g + 2, 0, air);
        p.set(-2, g + 3, 0, slab(Blocks.END_STONE_BRICK_SLAB, true));
        switch (role) {
            case FirstVillagePiece.MENDER -> mender(p, shell);
            case FirstVillagePiece.GATHERER -> gatherer(p, shell);
            default -> {
                if (roll < 0.34 && shell != ROUND) mural(p, (int) (p.rand(77) * MURALS.length));
                else if (roll < 0.67) elderSeat(p);
                else coralNiche(p);
            }
        }
        // Inside, a light hung from the roof.
        p.set(1, g + (shell == ROUND ? 4 : shell == LEAN_TO ? 4 : 6), 0, rod(Direction.DOWN));
    }

    /**
     * A gabled hall, its ridge running out from the well: corner posts of purpur on void slate, a solid back wall, low
     * balustraded sides open above, a wide front under a stepped lintel, and a steep roof of purpur and end stone brick
     * stairs with its eaves over the sides and back, a crying obsidian boss in the front gable.
     */
    private static void hall(FirstVillagePiece.Plot p, boolean porch) {
        int g = p.g;
        for (int f = -2; f <= 3; f++)
            for (int s = -3; s <= 3; s++) {
                boolean post = (f == -2 || f == 3 || f == 1) && Math.abs(s) == 3;
                if (post) {
                    p.set(f, g, s, b(ModGround.POLISHED_VOID_SLATE.get()));
                    p.fill(f, g + 1, s, f, g + 3, s, b(Blocks.PURPUR_PILLAR));
                } else if (f == 3) {
                    for (int y = g; y <= g + 3; y++) p.set(f, y, s, wall(p, f, y, s));
                } else if (Math.abs(s) == 3) {
                    p.set(f, g, s, wall(p, f, g, s));
                    p.set(f, g + 1, s, b(Blocks.END_STONE_BRICK_WALL));
                } else if (f == -2 && Math.abs(s) == 2) {
                    for (int y = g; y <= g + 3; y++) p.set(f, y, s, wall(p, f, y, s));
                }
            }
        // The front's stepped lintel over a three-wide way in.
        for (int s = -1; s <= 1; s += 2) p.set(-2, g + 3, s, stairsTop(Blocks.END_STONE_BRICK_STAIRS, p.towardAxis(s).getOpposite()));
        // Two slit windows in the back wall.
        for (int s = -2; s <= 2; s += 4) p.fill(3, g + 1, s, 3, g + 2, s, b(Blocks.AIR));
        // The wall plate, then the roof: four rows of stairs either side and a ridge, the back eave over f = 4.
        for (int f = -2; f <= 3; f++)
            for (int s = -3; s <= 3; s += 6) p.set(f, g + 4, s, b(Blocks.END_STONE_BRICKS));
        for (int f = -2; f <= 4; f++) {
            for (int row = 0; row < 4; row++) {
                int y = g + 4 + row, s = 4 - row;
                p.set(f, y, s, roofStair(p, f, y, s, row, p.left()));
                p.set(f, y, -s, roofStair(p, f, y, -s, row, p.right()));
            }
            p.set(f, g + 7, 0, b(Blocks.END_STONE_BRICKS));
            p.set(f, g + 8, 0, slab(Blocks.END_STONE_BRICK_SLAB, false));
        }
        // The gables: the front one set back a block under the roof's overhang when it has a porch.
        int front = porch ? -1 : -2;
        for (int f : new int[] {front, 3})
            for (int row = 0; row < 3; row++)
                for (int s = -(3 - row); s <= 3 - row; s++) {
                    int y = g + 4 + row;
                    p.set(f, y, s, wall(p, f, y, s));
                }
        p.set(front, g + 5, 0, b(Blocks.CRYING_OBSIDIAN));
        p.set(3, g + 5, 0, b(Blocks.PURPUR_PILLAR));
        if (porch) porchGable(p);
    }

    /**
     * The hall's front, its gable set back under the overhang: a purpur tie beam over the doorway's lintel, barge boards
     * stepping up under the verge, an End Rod hung from the ridge in the gable's shadow and a finial on the ridge's end,
     * the crying obsidian boss deep in the gable. Nothing stands over the path outside the doorway.
     */
    private static void porchGable(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int s = -2; s <= 2; s++) p.set(-2, g + 4, s, pillar(Blocks.PURPUR_PILLAR, p.right().getAxis()));
        for (int side = -1; side <= 1; side += 2) {
            Direction outward = side > 0 ? p.right() : p.left();
            p.set(-2, g + 5, 2 * side, stairsTop(Blocks.PURPUR_STAIRS, outward));
            p.set(-2, g + 6, side, stairsTop(Blocks.PURPUR_STAIRS, outward));
            // The gable's flanks inside the overhang, either side of the boss.
            p.set(-1, g + 5, side, b(Blocks.PURPUR_BLOCK));
        }
        p.set(-2, g + 5, 0, b(Blocks.AIR));
        p.set(-2, g + 6, 0, rod(Direction.DOWN));
        p.set(-2, g + 8, 0, b(Blocks.END_STONE_BRICK_WALL));
        p.set(-2, g + 9, 0, rod(Direction.UP));
    }

    /**
     * A lean-to: a tall back wall with a crenellated parapet and two buttresses, side walls stepping down with the roof,
     * and a single-pitch roof falling to an open front between two posts.
     */
    private static void leanTo(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int f = -2; f <= 3; f++) {
            int roof = g + 4 + (f + 2) / 2; // g+4 at the front, g+6 at the back
            for (int s = -3; s <= 3; s++) {
                if (f == 3) {
                    for (int y = g; y <= g + 6; y++) p.set(f, y, s, wall(p, f, y, s));
                    if ((s & 1) == 0) p.set(f, g + 7, s, b(Blocks.END_STONE_BRICK_WALL));
                } else if (Math.abs(s) == 3) {
                    if (f == -2) {
                        p.set(f, g, s, b(ModGround.POLISHED_VOID_SLATE.get()));
                        p.fill(f, g + 1, s, f, roof - 1, s, b(Blocks.PURPUR_PILLAR));
                    } else {
                        for (int y = g; y < roof; y++) p.set(f, y, s, wall(p, f, y, s));
                        if (f == 0 || f == 1) p.set(f, g + 2, s, b(Blocks.AIR)); // a window
                    }
                }
            }
            // The roof, one step up every two rows, its side eaves stepping down.
            for (int s = -4; s <= 4; s++) {
                BlockState st;
                if (Math.abs(s) == 4) st = stairs(Blocks.PURPUR_STAIRS, s > 0 ? p.left() : p.right());
                else if (((f + 2) & 1) == 0) st = roofStair(p, f, roof, s, 2, p.out());
                else st = p.rand(f, roof + 3, s) < 0.75 ? b(Blocks.PURPUR_BLOCK) : b(ModCities.CRUMBLED_PURPUR.get());
                p.set(f, roof, s, st);
            }
        }
        // The front beam, and the buttresses proud of the back wall.
        for (int s = -2; s <= 2; s++) p.set(-2, g + 3, s, Math.abs(s) == 2 ? b(Blocks.END_STONE_BRICKS) : stairsTop(Blocks.END_STONE_BRICK_STAIRS, p.out()));
        for (int s = -3; s <= 3; s += 6) {
            p.foundation(4, g - 1, s, b(ModGround.VOID_SLATE_BRICKS.get()));
            p.fill(4, g, s, 4, g + 2, s, b(Blocks.END_STONE_BRICKS));
            p.set(4, g + 3, s, stairs(Blocks.END_STONE_BRICK_STAIRS, p.in()));
        }
        p.fill(3, g + 2, -1, 3, g + 3, -1, b(Blocks.AIR)); // a high window
    }

    /**
     * A round hut, corbelled: a ring of wall three high, then rings stepping in under a slab cap with a crying obsidian
     * finial and an end rod; purpur jambs at the door and two windows.
     */
    private static void round(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int f = -3; f <= 4; f++)
            for (int s = -4; s <= 4; s++) {
                double d = Math.hypot(f - 0.5, s);
                if (d > 2.25 && d <= 3.25) for (int y = g; y <= g + 2; y++) p.set(f, y, s, wall(p, f, y, s));
                if (d > 1.6 && d <= 3.25) p.set(f, g + 3, s, d > 2.9 ? stairs(Blocks.PURPUR_STAIRS, inward(p, f, s)) : wall(p, f, g + 3, s));
                if (d > 0.9 && d <= 2.9) p.set(f, g + 4, s, d > 2.2 ? roofStair(p, f, g + 4, s, 2, inward(p, f, s)) : b(Blocks.END_STONE_BRICKS));
                if (d <= 2.2) p.set(f, g + 5, s, d > 1.2 ? slab(Blocks.END_STONE_BRICK_SLAB, false) : b(Blocks.PURPUR_BLOCK));
            }
        p.set(0, g + 6, 0, b(Blocks.CRYING_OBSIDIAN));
        p.set(1, g + 6, 0, slab(Blocks.PURPUR_SLAB, false));
        p.set(0, g + 7, 0, rod(Direction.UP));
        for (int s = -1; s <= 1; s += 2) p.fill(-2, g, s, -2, g + 2, s, b(Blocks.PURPUR_PILLAR));
        for (int s = -3; s <= 3; s += 6) p.set(0, g + 1, s, b(Blocks.AIR));
        for (int s = -3; s <= 3; s += 6) p.set(1, g + 1, s, b(Blocks.AIR));
    }

    /** The direction from local (f, s) toward a round hut's middle (f 0.5, s 0), to the nearest axis. */
    private static Direction inward(FirstVillagePiece.Plot p, double f, double s) {
        double df = 0.5 - f, ds = -s;
        if (Math.abs(df) >= Math.abs(ds)) return df > 0 ? p.out() : p.in();
        return ds > 0 ? p.right() : p.left();
    }

    // ---- furnishings ----

    /** The Mender's workshop: a crying obsidian bench along the back with crystals growing on it, and spare stone outside. */
    private static void mender(FirstVillagePiece.Plot p, int shell) {
        int g = p.g;
        for (int s = -1; s <= 1; s++) p.set(2, g, s, b(Blocks.CRYING_OBSIDIAN));
        p.set(2, g + 1, 0, cluster(Blocks.AMETHYST_CLUSTER, Direction.UP));
        p.set(2, g + 1, -1, cluster(ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get(), Direction.UP));
        p.set(2, g + 1, 1, cluster(Blocks.LARGE_AMETHYST_BUD, Direction.UP));
        // A block to work at: polished void slate with a slab of purpur on it.
        p.set(0, g, shell == ROUND ? 1 : 2, b(ModGround.POLISHED_VOID_SLATE.get()));
        p.set(0, g + 1, shell == ROUND ? 1 : 2, slab(Blocks.PURPUR_SLAB, false));
        // Outside, by the side wall: what the Mender works with.
        int side = p.rand(91) < 0.5 ? -5 : 5;
        for (int f = 0; f <= 1; f++) {
            int t = p.ground(f, side);
            if (t < -100 || Math.abs(t - (g - 1)) > 1) continue;
            p.set(f, t + 1, side, f == 0 ? b(Blocks.OBSIDIAN) : b(Blocks.CRYING_OBSIDIAN));
            if (f == 0) p.set(f, t + 2, side, slab(Blocks.PURPUR_SLAB, false));
        }
    }

    /** The Gatherer's house: the gathered orbs glow in the back wall, and the floor is grown over where they are tended. */
    private static void gatherer(FirstVillagePiece.Plot p, int shell) {
        int g = p.g;
        for (int s = -1; s <= 1; s++) p.set(3, g + 1, s, b(Blocks.PEARLESCENT_FROGLIGHT));
        for (int f = -1; f <= 2; f++)
            for (int s = -1; s <= 1; s++) {
                if (f == 0 && s == 0) continue;
                double r = p.rand(f, 60, s);
                if (r < 0.5) p.set(f, g - 1, s, b(Blocks.SCULK));
                else if (r < 0.7) p.set(f, g, s, VEIN);
            }
        // A basin of slabs before the glowing wall, an orb's light in it.
        p.set(2, g, 0, slab(Blocks.END_STONE_BRICK_SLAB, false));
        if (shell != ROUND) for (int s = -2; s <= 2; s += 4) p.set(2, g, s, b(Blocks.VERDANT_FROGLIGHT));
    }

    /** Murals (5 wide, 4 tall, top row first): B obsidian, C crying obsidian, S sculk, P purpur, . the wall. */
    private static final String[][] MURALS = {
            {"..C..", ".BBB.", "..B..", "SSBSS"}, // one kneels at the well
            {"BBB.C", "B.B.B", "B.B.B", "BBB.B"}, // they leave by the frame
            {"B...B", ".BBB.", "..C..", "SPPPS"}, // a dragon over the island
    };

    /** A bare shelter with a mural of the First's story set into its back wall, and bleached coral fans before it. */
    private static void mural(FirstVillagePiece.Plot p, int which) {
        int g = p.g;
        String[] m = MURALS[which];
        for (int row = 0; row < 4; row++)
            for (int i = 0; i < 5; i++) {
                int s = i - 2, y = g + 3 - row;
                p.set(3, y, s, switch (m[row].charAt(i)) {
                    case 'B' -> b(Blocks.OBSIDIAN);
                    case 'C' -> b(Blocks.CRYING_OBSIDIAN);
                    case 'S' -> b(Blocks.SCULK);
                    case 'P' -> b(Blocks.PURPUR_BLOCK);
                    default -> b(Blocks.END_STONE_BRICKS);
                });
            }
        for (int s = -2; s <= 2; s += 4) p.set(2, g, s, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
    }

    /** An Elder's seat: a purpur throne against the back wall, a crying obsidian headstone, end rods either side. */
    private static void elderSeat(FirstVillagePiece.Plot p) {
        int g = p.g;
        p.set(2, g, 0, stairs(Blocks.PURPUR_STAIRS, p.out()));
        for (int s = -1; s <= 1; s += 2) p.set(2, g, s, slab(Blocks.PURPUR_SLAB, false));
        p.set(3, g + 1, 0, b(Blocks.PURPUR_PILLAR));
        p.set(3, g + 2, 0, b(Blocks.CRYING_OBSIDIAN));
        for (int s = -1; s <= 1; s += 2) p.set(2, g + 2, s, rod(p.in()));
        p.set(0, g - 1, 0, b(Blocks.AMETHYST_BLOCK));
        for (int s = -1; s <= 1; s += 2) p.set(0, g - 1, s, b(Blocks.PURPUR_BLOCK));
    }

    /** A bare shelter keeps what the First welcome: bleached coral, set in end stone at the back. */
    private static void coralNiche(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int s = -1; s <= 1; s += 2) {
            p.set(2, g - 1, s, b(Blocks.END_STONE));
            p.set(2, g, s, b(ModCoral.BLEACHED_DOMAIN_CORAL.get()));
        }
        p.set(2, g, 0, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
        p.set(-1, g, -1, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
    }

    // ---- the Wayfinder ----

    /**
     * The Wayfinder's waystone on a paved round: an obelisk on a stepped plinth (obsidian, purpur, crying obsidian) or a
     * ring of four small stones round a lower post, an End Rod on top pointing to the nearest Lattice Gate (up, if none
     * is near), and a cairn at the round's edge toward it.
     */
    static void waystone(FirstVillagePiece.Plot p, int gateDir, double roll) {
        int g = p.g;
        Direction to = gateDir < 0 ? Direction.UP : Direction.from2DDataValue(gateDir);
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                boolean rim = Math.max(Math.abs(f), Math.abs(s)) == 2, corner = Math.abs(f) == 2 && Math.abs(s) == 2;
                if (corner && roll < 0.5) continue; // the obelisk's round is rounded
                p.foundation(f, g - 2, s, b(Blocks.END_STONE));
                p.set(f, g - 1, s, rim ? plinth(p, f, s) : ((f + s) & 1) == 0 ? b(Blocks.END_STONE_BRICKS) : b(ModLith.WORN_END_STONE.get()));
                p.fill(f, g, s, f, g + 5, s, b(Blocks.AIR));
            }
        if (roll < 0.5) {
            p.set(0, g, 0, b(ModGround.POLISHED_VOID_SLATE.get()));
            p.set(1, g, 0, stairs(Blocks.END_STONE_BRICK_STAIRS, p.in()));
            p.set(-1, g, 0, stairs(Blocks.END_STONE_BRICK_STAIRS, p.out()));
            p.set(0, g, 1, stairs(Blocks.END_STONE_BRICK_STAIRS, p.left()));
            p.set(0, g, -1, stairs(Blocks.END_STONE_BRICK_STAIRS, p.right()));
            for (int[] c : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) p.set(c[0], g, c[1], slab(Blocks.END_STONE_BRICK_SLAB, false));
            p.set(0, g + 1, 0, b(Blocks.OBSIDIAN));
            p.set(0, g + 2, 0, b(Blocks.PURPUR_PILLAR));
            p.set(0, g + 3, 0, b(Blocks.CRYING_OBSIDIAN));
            p.set(0, g + 4, 0, rod(to));
        } else {
            for (int[] c : new int[][] {{2, 2}, {2, -2}, {-2, 2}, {-2, -2}}) {
                p.fill(c[0], g, c[1], c[0], g + 1, c[1], b(Blocks.OBSIDIAN));
                if (p.rand(c[0] * 3 + c[1] + 50) < 0.5) p.set(c[0], g + 2, c[1], b(Blocks.CRYING_OBSIDIAN));
            }
            p.set(0, g, 0, b(Blocks.OBSIDIAN));
            p.set(0, g + 1, 0, b(Blocks.PURPUR_PILLAR));
            p.set(0, g + 2, 0, b(Blocks.CRYING_OBSIDIAN));
            p.set(0, g + 3, 0, rod(to));
        }
        // A cairn at the edge toward the gate.
        if (gateDir >= 0) {
            int dx = to.getStepX(), dz = to.getStepZ();
            int f = (p.fx * dx + p.fz * dz) * 3, s = (-p.fz * dx + p.fx * dz) * 3;
            if (f <= 3) {
                int t = p.ground(f, s);
                if (t > -100) {
                    p.set(f, t + 1, s, b(ModGround.COBBLED_VOID_SLATE.get()));
                    p.set(f, t + 2, s, slab(Blocks.END_STONE_BRICK_SLAB, false));
                }
            }
        }
    }

    // ---- camps ----

    /** A small camp on a diagonal: a tent, a glow pit, a cairn, a fallen stone or a storage alcove, on a 5×5 of ground. */
    static void camp(FirstVillagePiece.Plot p, int type) {
        int g = p.g;
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                if (Math.abs(f) == 2 && Math.abs(s) == 2) continue;
                p.foundation(f, g - 1, s, b(Blocks.END_STONE));
                p.fill(f, g, s, f, g + 4, s, b(Blocks.AIR));
            }
        switch (type) {
            case TENT -> {
                for (int f = -1; f <= 1; f++) {
                    for (int s = -2; s <= 2; s += 4) p.set(f, g, s, stairs(Blocks.PURPUR_STAIRS, s > 0 ? p.left() : p.right()));
                    for (int s = -1; s <= 1; s += 2) p.set(f, g + 1, s, stairs(Blocks.END_STONE_BRICK_STAIRS, s > 0 ? p.left() : p.right()));
                    p.set(f, g + 2, 0, slab(Blocks.END_STONE_BRICK_SLAB, false));
                    p.set(f, g - 1, 0, b(ModLith.WORN_END_STONE.get()));
                }
                for (int s = -1; s <= 1; s++) p.set(1, g, s, wall(p, 1, g + 1, s));
                p.set(1, g + 1, 0, wall(p, 1, g + 2, 0));
                p.set(0, g, 0, b(ModCoral.BLEACHED_DOMAIN_CORAL.get()));
                p.set(-2, g, 1, rod(Direction.UP));
            }
            case GLOW_PIT -> {
                for (int f = -1; f <= 1; f++)
                    for (int s = -1; s <= 1; s++) p.set(f, g - 1, s, b(ModGround.POLISHED_VOID_SLATE.get()));
                p.set(0, g - 1, 0, b(Blocks.OCHRE_FROGLIGHT));
                p.set(0, g - 2, 0, b(Blocks.OBSIDIAN));
                p.set(2, g, 0, stairs(Blocks.END_STONE_BRICK_STAIRS, p.out()));
                p.set(-2, g, 0, stairs(Blocks.END_STONE_BRICK_STAIRS, p.in()));
                p.set(0, g, 2, stairs(Blocks.PURPUR_STAIRS, p.right()));
                p.set(0, g, -2, stairs(Blocks.PURPUR_STAIRS, p.left()));
                p.set(1, g, 1, b(Blocks.END_STONE_BRICKS));
                p.set(1, g + 1, 1, cluster(Blocks.AMETHYST_CLUSTER, Direction.UP));
                p.set(-1, g, -1, b(ModLith.WORN_END_STONE.get()));
                p.set(-1, g + 1, -1, cluster(ModShelf.SHELF_CRYSTAL_CLUSTER.get(), Direction.UP));
            }
            case CAIRN -> {
                p.set(0, g, 0, b(ModGround.COBBLED_VOID_SLATE.get()));
                p.set(0, g + 1, 0, b(Blocks.END_STONE_BRICKS));
                p.set(0, g + 2, 0, b(Blocks.PURPUR_BLOCK));
                p.set(0, g + 3, 0, b(Blocks.CRYING_OBSIDIAN));
                p.set(0, g + 4, 0, slab(Blocks.END_STONE_BRICK_SLAB, false));
                p.set(1, g, 0, slab(Blocks.END_STONE_BRICK_SLAB, false));
                p.set(0, g, 1, b(ModGround.COBBLED_VOID_SLATE.get()));
                p.set(-1, g, -1, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
                p.set(1, g, -1, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
                for (int[] c : new int[][] {{-1, 1}, {2, 1}, {-2, 0}, {1, 2}}) {
                    if (p.rand(c[0] * 5 + c[1] + 30) < 0.5) p.set(c[0], g - 1, c[1], b(Blocks.SCULK));
                    else p.set(c[0], g, c[1], VEIN);
                }
            }
            case FALLEN -> {
                for (int f = -1; f <= 1; f++) p.set(f, g, 0, b(Blocks.OBSIDIAN));
                p.set(2, g, 0, b(Blocks.CRYING_OBSIDIAN));
                for (int f = -1; f <= 1; f++) p.set(f, g - 1, 1, b(Blocks.OBSIDIAN));
                p.set(-2, g, 1, b(ModGround.COBBLED_VOID_SLATE.get()));
                p.set(1, g, -1, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
                p.set(-1, g, -1, VEIN);
                p.set(0, g + 1, 0, VEIN);
                p.set(-2, g - 1, -1, b(Blocks.SCULK));
            }
            default -> {
                for (int s = -2; s <= 2; s++) {
                    p.set(2, g, s, wall(p, 2, g + 1, s));
                    p.set(2, g + 1, s, Math.abs(s) == 2 ? b(Blocks.PURPUR_PILLAR) : wall(p, 2, g + 2, s));
                    p.set(2, g + 2, s, slab(Blocks.PURPUR_SLAB, false));
                    p.set(1, g + 2, s, slab(Blocks.PURPUR_SLAB, true));
                }
                for (int s = -2; s <= 2; s += 4) {
                    p.set(1, g, s, wall(p, 1, g + 1, s));
                    p.set(1, g + 1, s, b(Blocks.END_STONE_BRICK_WALL));
                }
                p.set(1, g, 0, b(Blocks.AMETHYST_BLOCK));
                p.set(1, g + 1, 0, cluster(Blocks.AMETHYST_CLUSTER, Direction.UP));
                p.set(1, g, -1, b(ModCoral.BLEACHED_DOMAIN_CORAL.get()));
                p.set(1, g, 1, slab(Blocks.END_STONE_BRICK_SLAB, false));
                p.set(0, g - 1, 0, b(ModLith.WORN_END_STONE.get()));
            }
        }
    }

    // ---- yards ----

    /**
     * A yard on an otherwise empty side, on a 5×5 of ground (f -2 to 2, s -2 to 2, open toward the well at f -2): a
     * walled garden of Breath Moss and chorus loam beds, a lean-to store of stone stock, a stepped shrine, or a
     * workyard where the Mender's stone is cut. Each has a light.
     */
    static void yard(FirstVillagePiece.Plot p, int type) {
        int g = p.g;
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                p.foundation(f, g - 2, s, b(Blocks.END_STONE));
                if (p.inClip(f, g - 1, s) && p.at(f, g - 1, s).isAir()) p.set(f, g - 1, s, b(Blocks.END_STONE));
                p.fill(f, g, s, f, g + 5, s, b(Blocks.AIR));
            }
        switch (type) {
            case GARDEN -> garden(p);
            case STORE -> store(p);
            case SHRINE -> shrine(p);
            case WORKYARD -> workyard(p);
            default -> hut(p);
        }
    }

    /**
     * A small round hut where a village has one house or none: a ring of wall three high with a doorway toward the
     * well and two windows, a corbelled cap of purpur stairs under a crying obsidian boss and an End Rod; inside, a stair
     * to sit on, bleached coral and a hung light.
     */
    private static void hut(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                double d = Math.hypot(f, s);
                if (d > 2.5) continue;
                boolean wall = d > 1.5;
                p.set(f, g - 1, s, wall ? plinth(p, f, s) : floor(p, f, s));
                if (wall) for (int y = g; y <= g + 2; y++) p.set(f, y, s, wall(p, f, y, s));
                p.set(f, g + 3, s, wall ? stairs(Blocks.PURPUR_STAIRS, inward(p, f + 0.5, s)) : b(Blocks.END_STONE_BRICKS));
                if (d <= 1.0) p.set(f, g + 4, s, d == 0 ? b(Blocks.CRYING_OBSIDIAN) : slab(Blocks.END_STONE_BRICK_SLAB, false));
                else if (d < 1.5) p.set(f, g + 4, s, stairs(Blocks.END_STONE_BRICK_STAIRS, inward(p, f + 0.5, s)));
            }
        // Low buttresses in the corners the ring leaves.
        for (int[] c : new int[][] {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            p.set(c[0], g - 1, c[1], plinth(p, c[0], c[1]));
            p.set(c[0], g, c[1], wall(p, c[0], g, c[1]));
            p.set(c[0], g + 1, c[1], stairs(Blocks.END_STONE_BRICK_STAIRS, inward(p, c[0] + 0.5, c[1])));
        }
        p.set(0, g + 5, 0, rod(Direction.UP));
        p.fill(-2, g, 0, -2, g + 1, 0, b(Blocks.AIR));
        p.set(-2, g + 2, 0, stairsTop(Blocks.END_STONE_BRICK_STAIRS, p.out()));
        for (int s = -2; s <= 2; s += 4) p.set(0, g + 1, s, b(Blocks.AIR));
        p.set(1, g, 0, stairs(Blocks.PURPUR_STAIRS, p.out()));
        p.set(1, g, 1, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
        p.set(0, g + 2, 0, rod(Direction.DOWN));
    }

    /** Whether local (f, s) is on a garden's low wall: its rim, open at the front's middle. */
    private static boolean gardenWall(int f, int s) {
        return (Math.abs(f) == 2 || Math.abs(s) == 2) && !(f == -2 && s == 0);
    }

    /** A wall block joined to its neighbours on the garden's rim (a post where the line turns or ends). */
    private static BlockState fence(FirstVillagePiece.Plot p, Block block, int f, int s, java.util.function.BiPredicate<Integer, Integer> on) {
        BlockState st = block.defaultBlockState();
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        Direction[] dirs = {p.out(), p.in(), p.right(), p.left()};
        boolean[] joined = new boolean[4];
        for (int i = 0; i < 4; i++) {
            joined[i] = on.test(f + steps[i][0], s + steps[i][1]);
            if (joined[i]) st = st.setValue(wallSide(dirs[i]), net.minecraft.world.level.block.state.properties.WallSide.LOW);
        }
        boolean straight = joined[0] && joined[1] && !joined[2] && !joined[3] || joined[2] && joined[3] && !joined[0] && !joined[1];
        return st.setValue(net.minecraft.world.level.block.WallBlock.UP, !straight);
    }

    private static net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.WallSide> wallSide(Direction d) {
        return switch (d) {
            case NORTH -> net.minecraft.world.level.block.WallBlock.NORTH_WALL;
            case SOUTH -> net.minecraft.world.level.block.WallBlock.SOUTH_WALL;
            case EAST -> net.minecraft.world.level.block.WallBlock.EAST_WALL;
            default -> net.minecraft.world.level.block.WallBlock.WEST_WALL;
        };
    }

    /**
     * A walled garden: a low end stone brick wall round it with a gap toward the well and a lamp on its far corner,
     * two beds either side of a worn path, one of glowing Breath Moss with Grove Sprouts, the other of chorus loam
     * with bleached coral and shelf crystal buds the First set out.
     */
    private static void garden(FirstVillagePiece.Plot p) {
        int g = p.g;
        boolean mossLeft = p.rand(10) < 0.5;
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                if (gardenWall(f, s)) {
                    p.set(f, g - 1, s, plinth(p, f, s));
                    p.set(f, g, s, fence(p, Blocks.END_STONE_BRICK_WALL, f, s, VillagePlots::gardenWall));
                    continue;
                }
                if (s == 0) {
                    p.set(f, g - 1, s, p.rand(f, 3, s) < 0.6 ? b(ModLith.WORN_END_STONE.get()) : b(Blocks.END_STONE_BRICKS));
                    continue;
                }
                boolean moss = s < 0 == mossLeft;
                double r = p.rand(f, 5, s);
                if (moss) {
                    p.set(f, g - 1, s, b(ModBloom.BREATH_MOSS.get()));
                    if (r < 0.7) p.set(f, g, s, b(ModBloom.GROVE_SPROUT.get()));
                } else {
                    p.set(f, g - 1, s, b(ModGround.CHORUS_LOAM.get()));
                    if (r < 0.4) p.set(f, g, s, b(ModCoral.BLEACHED_DOMAIN_CORAL.get()));
                    else if (r < 0.65) p.set(f, g, s, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
                    else if (r < 0.85) p.set(f, g, s, cluster(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), Direction.UP));
                }
            }
        p.set(2, g + 1, 2, rod(Direction.UP));
        p.set(2, g + 1, -2, slab(Blocks.END_STONE_BRICK_SLAB, false));
    }

    /**
     * A lean-to store: a back wall two high under a slab roof on purpur posts, stone stock stacked under it (purpur
     * pillars laid crosswise, crumbled purpur, cobbled void slate), an amethyst block with its cluster, a lamp hung
     * from the roof.
     */
    private static void store(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int s = -2; s <= 2; s++) {
            p.set(2, g - 1, s, plinth(p, 2, s));
            p.set(2, g, s, wall(p, 2, g, s));
            p.set(2, g + 1, s, wall(p, 2, g + 1, s));
            p.set(2, g + 2, s, stairs(Blocks.END_STONE_BRICK_STAIRS, p.in()));
            for (int f = 0; f <= 1; f++) p.set(f, g + 2, s, slab(Blocks.PURPUR_SLAB, f == 1));
            p.set(-1, g + 2, s, Math.abs(s) == 2 ? slab(Blocks.PURPUR_SLAB, false) : stairs(Blocks.PURPUR_STAIRS, p.out()));
        }
        for (int s = -2; s <= 2; s += 4) {
            p.set(0, g - 1, s, b(ModGround.POLISHED_VOID_SLATE.get()));
            p.fill(0, g, s, 0, g + 1, s, b(Blocks.PURPUR_PILLAR));
        }
        for (int f = 0; f <= 1; f++)
            for (int s = -1; s <= 1; s++) p.set(f, g - 1, s, floor(p, f, s));
        // The stock.
        p.set(1, g, -1, pillar(Blocks.PURPUR_PILLAR, p.out().getAxis()));
        p.set(1, g, 0, pillar(Blocks.PURPUR_PILLAR, p.out().getAxis()));
        p.set(1, g + 1, -1, pillar(Blocks.PURPUR_PILLAR, p.out().getAxis()));
        p.set(1, g, 1, b(ModCities.CRUMBLED_PURPUR.get()));
        p.set(1, g + 1, 1, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
        p.set(0, g, 1, b(ModGround.COBBLED_VOID_SLATE.get()));
        p.set(0, g, -1, b(Blocks.AMETHYST_BLOCK));
        p.set(0, g + 1, -1, cluster(Blocks.AMETHYST_CLUSTER, Direction.UP));
        p.set(1, g + 1, 0, rod(Direction.DOWN));
        // Overflow out front: a slab of void slate and a block of crumbled purpur.
        p.set(-1, g, 2, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
        p.set(-2, g, -2, b(ModCities.CRUMBLED_PURPUR.get()));
    }

    /**
     * A shrine: a stepped void slate dais, a stele of obsidian and crying obsidian under an End Rod, rods on the walls
     * either side, an offering of amethyst before it, bleached coral at the dais's front corners, sculk round its foot.
     */
    private static void shrine(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int f = -1; f <= 2; f++)
            for (int s = -1; s <= 1; s++) p.set(f, g - 1, s, (f + s & 1) == 0 ? b(ModGround.POLISHED_VOID_SLATE.get()) : b(ModGround.VOID_SLATE_TILES.get()));
        for (int s = -1; s <= 1; s++) p.set(-2, g, s, stairs(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), p.out()));
        for (int f = -1; f <= 2; f++)
            for (int s = -2; s <= 2; s += 4) p.set(f, g, s, stairs(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), s > 0 ? p.left() : p.right()));
        p.fill(-1, g, -1, 1, g, 1, b(ModGround.POLISHED_VOID_SLATE.get()));
        p.set(0, g, 0, b(Blocks.AMETHYST_BLOCK));
        p.set(0, g + 1, 0, cluster(Blocks.AMETHYST_CLUSTER, Direction.UP));
        // The stele.
        p.set(2, g, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
        p.set(2, g + 1, 0, b(Blocks.OBSIDIAN));
        p.set(2, g + 2, 0, b(Blocks.CRYING_OBSIDIAN));
        p.set(2, g + 3, 0, b(Blocks.OBSIDIAN));
        p.set(2, g + 4, 0, rod(Direction.UP));
        for (int s = -1; s <= 1; s += 2) {
            p.set(2, g + 1, s, b(ModGround.POLISHED_VOID_SLATE_WALL.get()));
            p.set(2, g + 2, s, rod(Direction.UP));
            p.set(-1, g + 1, s, b(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()));
        }
        for (int[] c : new int[][] {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            if (p.rand(c[0] * 3 + c[1] + 20) < 0.5) p.set(c[0], g - 1, c[1], b(Blocks.SCULK));
            else p.set(c[0], g, c[1], VEIN);
        }
    }

    /**
     * A workyard: rough obsidian and void slate stock in piles, a work block of polished slate with a slab on it and a
     * stair to sit on, chips about, and a lamp post.
     */
    private static void workyard(FirstVillagePiece.Plot p) {
        int g = p.g;
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                double r = p.rand(f, 2, s);
                p.set(f, g - 1, s, r < 0.4 ? b(ModLith.WORN_END_STONE.get()) : r < 0.55 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(Blocks.END_STONE));
            }
        // The stock piles.
        p.set(2, g, -2, b(Blocks.OBSIDIAN));
        p.set(2, g + 1, -2, b(Blocks.OBSIDIAN));
        p.set(2, g, -1, b(Blocks.CRYING_OBSIDIAN));
        p.set(1, g, -2, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
        p.set(2, g, 2, b(ModGround.COBBLED_VOID_SLATE.get()));
        p.set(2, g + 1, 2, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
        p.set(1, g, 2, stairs(ModGround.COBBLED_VOID_SLATE_STAIRS.get(), p.right()));
        // The work block and its seat.
        p.set(0, g, 0, b(ModGround.POLISHED_VOID_SLATE.get()));
        p.set(0, g + 1, 0, slab(Blocks.PURPUR_SLAB, false));
        p.set(-1, g, 0, stairs(Blocks.END_STONE_BRICK_STAIRS, p.out()));
        // Chips, and a lamp.
        p.set(1, g, 0, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
        p.set(0, g, -1, VEIN);
        p.set(-2, g, 2, b(Blocks.END_STONE_BRICK_WALL));
        p.set(-2, g + 1, 2, b(Blocks.END_STONE_BRICK_WALL));
        p.set(-2, g + 2, 2, rod(Direction.UP));
    }

    // ---- the gateway ----

    /**
     * A gateway across the path at the plot's origin, posts either side of a three-wide way: a lintelled gate of purpur
     * on obsidian under a crying obsidian beam, or two leaning monoliths whose crying obsidian tops nearly touch.
     */
    static void gateway(FirstVillagePiece.Plot p, boolean lintel) {
        int g = p.g;
        for (int s = -3; s <= 3; s++)
            for (int f = -1; f <= 1; f++) p.fill(f, g, s, f, g + 6, s, b(Blocks.AIR));
        for (int s = -2; s <= 2; s += 4) {
            p.foundation(0, g - 1, s, b(ModGround.VOID_SLATE_BRICKS.get()));
            for (int f = -1; f <= 1; f += 2) {
                p.foundation(f, g - 1, s, b(Blocks.END_STONE));
                p.set(f, g - 1, s, plinth(p, f, s));
            }
            p.set(0, g - 1, s + Integer.signum(s), plinth(p, 0, s + Integer.signum(s)));
        }
        if (lintel) {
            for (int s = -2; s <= 2; s += 4) {
                p.set(0, g, s, b(Blocks.OBSIDIAN));
                p.fill(0, g + 1, s, 0, g + 3, s, b(Blocks.PURPUR_PILLAR));
                p.set(0, g + 5, s, rod(Direction.UP));
            }
            for (int s = -3; s <= 3; s++) {
                BlockState st = Math.abs(s) == 3 ? stairsTop(Blocks.PURPUR_STAIRS, s > 0 ? p.left() : p.right())
                        : Math.abs(s) == 2 ? b(Blocks.CRYING_OBSIDIAN) : pillar(Blocks.PURPUR_PILLAR, p.right().getAxis());
                p.set(0, g + 4, s, st);
            }
            p.set(0, g + 5, 0, slab(Blocks.END_STONE_BRICK_SLAB, false));
            p.set(0, g + 3, 0, rod(Direction.DOWN));
        } else {
            for (int s = -2; s <= 2; s += 4) {
                int in = s - Integer.signum(s);
                p.fill(0, g, s, 0, g + 3, s, b(Blocks.OBSIDIAN));
                p.set(0, g, s + Integer.signum(s), b(Blocks.OBSIDIAN));
                p.set(0, g + 3, in, b(Blocks.OBSIDIAN));
                p.set(0, g + 4, in, b(Blocks.CRYING_OBSIDIAN));
                p.set(0, g + 4, s, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
            }
            p.set(0, g + 4, 0, rod(Direction.UP));
        }
    }
}
