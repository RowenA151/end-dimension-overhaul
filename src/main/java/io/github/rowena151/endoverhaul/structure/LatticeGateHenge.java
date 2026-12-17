package io.github.rowena151.endoverhaul.structure;

import static io.github.rowena151.endoverhaul.structure.LatticeGateForms.b;
import static io.github.rowena151.endoverhaul.structure.LatticeGateForms.rod;
import static io.github.rowena151.endoverhaul.structure.LatticeGateForms.slab;

import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Lattice Gate's henge form, in the gate's frame ({@link LatticeGateForms}): a sarsen ring of paired uprights
 * carrying a lintel ring round the court, some of it broken, toppled or fallen into the ditch; a gateway of taller stones
 * where the avenue crosses the ring; inside, a horseshoe of three trilithons (the great one behind the frame) round an
 * altar stone; a ditch and a low bank just inside the island's rim. With a village on the island only the far half
 * stands (a &lt;= 0: the village has its own stones) and the horseshoe opens toward the village; alone, the horseshoe
 * opens either way. Everything is laid out from the piece's seed alone, so each chunk builds its share of the same plan.
 */
final class LatticeGateHenge {
    private LatticeGateHenge() {}

    /** The sarsen ring's centre line and half width, from the court's middle. */
    private static final double RING = 7.2, BAND = 0.55;
    /** Lintels sit on uprights {@link #UP} high (y 0 to UP - 1). */
    private static final int UP = 4;
    private static final int FULL = 0, BROKEN = 1, FALLEN = 2, TENON = 3;
    /** Cells the plan has used (a, c from -{@link #G} to +{@link #G}), so later pieces keep clear of earlier ones. */
    private static final int G = 13;

    private static final class Plan {
        final LatticeGatePiece p;
        final boolean[][] taken = new boolean[2 * G + 1][2 * G + 1];
        /** The horseshoe's side: true puts it on a &gt;= 1, mirrored through the portal's middle. */
        final boolean mirror;

        Plan(LatticeGatePiece p, boolean mirror) {
            this.p = p;
            this.mirror = mirror;
        }

        boolean taken(int a, int c) {
            return Math.abs(a) > G || Math.abs(c) > G || taken[a + G][c + G];
        }

        void take(int a, int c) {
            if (Math.abs(a) <= G && Math.abs(c) <= G) taken[a + G][c + G] = true;
        }

        /** Whether the 3×3 round (a, c) is free of earlier stones. */
        boolean clear(int a, int c) {
            for (int da = -1; da <= 1; da++)
                for (int dc = -1; dc <= 1; dc++) if (taken(a + da, c + dc)) return false;
            return true;
        }

        void put(int a, int y, int c, BlockState s) {
            p.put(a, y, c, s);
            take(a, c);
        }

        /** The horseshoe's own frame: {@code a} as if it opened toward +a, mirrored when it opens toward -a. */
        int ha(int a) {
            return mirror ? 1 - a : a;
        }

        BlockState stair(Block block, int da, int dc, boolean top) {
            return LatticeGateForms.stair(p, block, da, dc, top);
        }
    }

    static void build(LatticeGatePiece p) {
        boolean village = p.village();
        Plan plan = new Plan(p, !village && p.rand(8000) < 0.5);
        framePosts(plan);
        horseshoe(plan);
        ring(plan);
        avenueStones(plan);
        ditch(plan);
        fallenLintels(plan);
    }

    // ---- the frame's own posts ----

    /** Low obsidian posts against the frame's sides, crying obsidian under an End Rod, stepped feet across the plane. */
    private static void framePosts(Plan q) {
        for (int side = -1; side <= 1; side += 2) {
            int a = side < 0 ? -2 : 3;
            q.put(a, 0, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
            q.put(a, 1, 0, b(Blocks.OBSIDIAN));
            q.put(a, 2, 0, b(Blocks.OBSIDIAN));
            q.put(a, 3, 0, b(Blocks.CRYING_OBSIDIAN));
            q.put(a, 4, 0, rod(Direction.UP));
            for (int dc = -1; dc <= 1; dc += 2) q.put(a, 0, dc, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), 0, -dc, false));
        }
    }

    // ---- the horseshoe ----

    /**
     * Three trilithons behind the frame: the great one straight behind it, uprights two deep and five high under a
     * lintel with stepped ends, the court seen through its slot; a lower one either side, across the court's edge.
     * An altar stone lies flat inside. Any of them may have lost its lintel or an upright.
     */
    private static void horseshoe(Plan q) {
        LatticeGatePiece p = q.p;
        Block polished = ModGround.POLISHED_VOID_SLATE.get();
        // The great trilithon at a -4 / -5, uprights at c ±1.
        boolean greatBroken = p.rand(8010) < 0.3;
        int brokenSide = p.rand(8011) < 0.5 ? -1 : 1;
        for (int c = -1; c <= 1; c += 2) {
            boolean broken = greatBroken && c == brokenSide;
            int h = broken ? 2 + (int) (p.rand(8012) * 2) : 5;
            for (int y = 0; y < h; y++) {
                q.put(q.ha(-4), y, c, sarsen(p, true, -4, y, c));
                if (y < h - 1 || broken) q.put(q.ha(-5), y, c, sarsen(p, true, -5, y, c));
            }
            if (broken) {
                q.put(q.ha(-4), h, c, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), q.mirror ? -1 : 1, 0, false));
            } else {
                // The back of the upright steps in at its top, toward the lintel.
                q.put(q.ha(-5), h - 1, c, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), q.mirror ? -1 : 1, 0, false));
            }
            q.put(q.ha(-4), -1, c, b(ModGround.VOID_SLATE_BRICKS.get()));
            q.put(q.ha(-5), -1, c, b(ModGround.VOID_SLATE_BRICKS.get()));
        }
        if (!greatBroken) {
            for (int c = -1; c <= 1; c++) q.put(q.ha(-4), 5, c, c == 0 && p.rand(8013) < 0.3 ? b(ModGround.VOID_SLATE_BRICKS.get()) : b(polished));
            for (int c = -2; c <= 2; c += 4) q.put(q.ha(-4), 5, c, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), 0, -c / 2, true));
            q.put(q.ha(-4), 6, 0, b(Blocks.CRYING_OBSIDIAN));
            q.put(q.ha(-4), 7, 0, rod(Direction.UP));
            for (int c = -1; c <= 1; c += 2) q.put(q.ha(-4), 6, c, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
        } else {
            // Its lintel lies across the court's back, cracked in two.
            int c0 = -brokenSide;
            q.put(q.ha(-6), 0, c0 * 2, b(polished));
            q.put(q.ha(-6), 0, c0 * 3, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), 0, -c0, false));
            q.put(q.ha(-6), 0, 0, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
            q.put(q.ha(-5), 0, 0, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
        }
        // The flanking trilithons at c ±3, uprights at a -2 and -4.
        for (int side = -1; side <= 1; side += 2) {
            int c = 3 * side;
            double roll = p.rand(8020 + side);
            boolean lintel = roll < 0.7, oneDown = roll > 0.88;
            for (int a : new int[] {-2, -4}) {
                boolean down = oneDown && a == -2;
                int h = down ? 2 : UP;
                for (int y = 0; y < h; y++) q.put(q.ha(a), y, c, sarsen(p, false, a, y, c));
                q.put(q.ha(a), -1, c, b(ModGround.VOID_SLATE_BRICKS.get()));
                if (down) q.put(q.ha(a), h, c, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
                else if (!lintel) q.put(q.ha(a), UP, c, b(ModGround.POLISHED_VOID_SLATE_WALL.get())); // the tenon shows
            }
            if (lintel && !oneDown) {
                for (int a = -4; a <= -2; a++) q.put(q.ha(a), UP, c, b(ModGround.POLISHED_VOID_SLATE.get()));
                q.put(q.ha(-5), UP, c, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), q.mirror ? -1 : 1, 0, true));
                if (p.rand(8030 + side) < 0.5) q.put(q.ha(-3), UP + 1, c, rod(Direction.UP));
            } else {
                // The lintel fell inward, onto the court.
                q.put(q.ha(-3), 0, c - side, b(ModGround.POLISHED_VOID_SLATE.get()));
                q.put(q.ha(-4), 0, c - side, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), q.mirror ? -1 : 1, 0, false));
            }
        }
        // The altar stone, flat between the great trilithon and the frame's post.
        for (int c = -1; c <= 1; c++) q.put(q.ha(-3), 0, c, slab(c == 0 ? ModGround.VOID_SLATE_TILE_SLAB.get() : ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
        q.p.put(q.ha(-3), -1, 0, b(Blocks.SCULK));
    }

    /** A block of a stone: obsidian veined with crying obsidian, or (the void slate stones) polished slate patched with bricks. */
    private static BlockState sarsen(LatticeGatePiece p, boolean obsidian, int a, int y, int c) {
        double n = p.rand(a * 131 + c * 17 + y * 7 + 8100);
        if (obsidian) return n < 0.1 + y * 0.03 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.OBSIDIAN);
        return n < 0.62 ? b(ModGround.POLISHED_VOID_SLATE.get()) : n < 0.88 ? b(ModGround.VOID_SLATE_BRICKS.get()) : b(ModGround.VOID_SLATE_TILES.get());
    }

    // ---- the sarsen ring ----

    /**
     * The ring: {@code n} stones round it, each about two cells of upright and a gap. A whole stone carries the
     * lintel, which runs on over the gap when its neighbour is whole too; a broken one stands short, its top split or
     * capped; a fallen one leaves a stump and lies outward across the ditch; a tall one with no lintel shows its tenon.
     */
    private static void ring(Plan q) {
        LatticeGatePiece p = q.p;
        int n = 12 + (int) (p.rand(8200) * 3);
        double turn = p.rand(8201) * Math.PI * 2;
        int[] state = new int[n];
        boolean[] obsidian = new boolean[n];
        for (int u = 0; u < n; u++) {
            double r = p.rand(8210 + u);
            state[u] = r < 0.58 ? FULL : r < 0.78 ? BROKEN : r < 0.9 ? FALLEN : TENON;
            obsidian[u] = p.rand(8260 + u) < 0.65;
        }
        int bound = (int) Math.ceil(RING + BAND) + 1;
        for (int a = -bound; a <= bound + 1; a++)
            for (int c = -bound; c <= bound; c++) {
                double r = Math.hypot(a - 0.5, c);
                if (Math.abs(r - RING) > BAND) continue;
                if (a >= -2 && a <= 3) continue; // the avenue's gap, both ways
                if (p.village() && a > 0) continue;
                if (!p.onIsland(a, c) || q.taken(a, c)) continue;
                double ang = Math.atan2(c, a - 0.5) + turn;
                double t = Math.floorMod((long) Math.floor(ang / (2 * Math.PI) * n * 1000), (long) n * 1000) / 1000.0;
                int u = (int) t;
                double frac = t - u;
                int out = outA(a, c), outC = outC(a, c);
                if (frac < 0.5) upright(q, a, c, u, state[u], obsidian[u], out, outC);
                else {
                    int next = (u + 1) % n;
                    // The gap: lintelled over when both its stones are whole, and most of those spans still hold.
                    if (state[u] == FULL && state[next] == FULL && p.rand(8300 + u) < 0.8) {
                        q.put(a, UP, c, lintel(p, a, c));
                        if (p.rand(8320 + u) < 0.22) q.put(a, UP + 1, c, rod(Direction.UP));
                    }
                }
            }
    }

    /** One cell of ring stone {@code u} at (a, c), outward along a by {@code oa} and along c by {@code oc}. */
    private static void upright(Plan q, int a, int c, int u, int state, boolean obsidian, int oa, int oc) {
        LatticeGatePiece p = q.p;
        q.put(a, -1, c, b(ModGround.VOID_SLATE_BRICKS.get())); // the socket
        switch (state) {
            case FULL -> {
                for (int y = 0; y < UP; y++) q.put(a, y, c, sarsen(p, obsidian, a, y, c));
                q.put(a, UP, c, lintel(p, a, c));
            }
            case TENON -> {
                for (int y = 0; y < UP; y++) q.put(a, y, c, sarsen(p, obsidian, a, y, c));
                q.put(a, UP, c, b(ModGround.POLISHED_VOID_SLATE_WALL.get()));
            }
            case BROKEN -> {
                int h = 2 + (int) (p.rand(a * 7 + c * 13 + 8400) * 2);
                for (int y = 0; y < h; y++) q.put(a, y, c, sarsen(p, obsidian, a, y, c));
                double top = p.rand(a * 11 + c * 3 + 8410);
                if (top < 0.45) q.put(a, h, c, q.stair(obsidian ? ModGround.COBBLED_VOID_SLATE_STAIRS.get() : ModGround.POLISHED_VOID_SLATE_STAIRS.get(),
                        top < 0.22 ? oa : -oa, top < 0.22 ? oc : -oc, false));
                else if (top < 0.75) q.put(a, h, c, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
                // A chip broken off at its foot.
                int fa = a + oa, fc = c + oc;
                if (p.rand(a * 5 + c * 19 + 8420) < 0.5 && p.onIsland(fa, fc) && !q.taken(fa, fc))
                    q.put(fa, 0, fc, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
            }
            default -> {
                // A stump, and the stone lying outward across the ditch, its broken end a step.
                q.put(a, 0, c, slab(obsidian ? ModGround.COBBLED_VOID_SLATE_SLAB.get() : ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
                for (int i = 1; i <= 3; i++) {
                    int la = a + oa * i, lc = c + oc * i;
                    if (!p.onIsland(la, lc) || q.taken(la, lc)) break;
                    BlockState s = i == 3 ? q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), -oa, -oc, false) : obsidian ? b(Blocks.OBSIDIAN) : b(ModGround.POLISHED_VOID_SLATE.get());
                    q.put(la, 0, lc, s);
                    q.p.put(la, -1, lc, b(ModGround.COBBLED_VOID_SLATE.get()));
                }
            }
        }
    }

    private static BlockState lintel(LatticeGatePiece p, int a, int c) {
        double n = p.rand(a * 29 + c * 71 + 8500);
        return n < 0.75 ? b(ModGround.POLISHED_VOID_SLATE.get()) : n < 0.93 ? b(ModGround.VOID_SLATE_BRICKS.get()) : b(ModGround.COBBLED_VOID_SLATE.get());
    }

    /** The outward step along a (or 0) from the court's middle at (a, c), to the nearer axis. */
    private static int outA(int a, int c) {
        double da = a - 0.5;
        return Math.abs(da) >= Math.abs(c) ? (da > 0 ? 1 : -1) : 0;
    }

    private static int outC(int a, int c) {
        double da = a - 0.5;
        return Math.abs(da) >= Math.abs(c) ? 0 : (c > 0 ? 1 : -1);
    }

    // ---- where the avenue crosses the ring ----

    /**
     * Taller stones either side of the avenue where it crosses the ring, five high under a lintel across the way when
     * both stand (no village); with a village only the far one, its tenon showing. An End Rod post either side of the
     * avenue beyond, where the island reaches.
     */
    private static void avenueStones(Plan q) {
        LatticeGatePiece p = q.p;
        for (int end = -1; end <= 1; end += 2) {
            int c = end * 7;
            boolean both = !p.village();
            for (int a : new int[] {-2, 3}) {
                if (a > 0 && !both) continue;
                if (!p.onIsland(a, c)) continue;
                q.put(a, -1, c, b(ModGround.VOID_SLATE_BRICKS.get()));
                for (int y = 0; y <= 4; y++) q.put(a, y, c, sarsen(p, true, a, y, c));
                int oa = a < 0 ? -1 : 1;
                q.put(a + oa, 0, c, q.stair(ModGround.VOID_SLATE_BRICK_STAIRS.get(), -oa, 0, false));
                q.put(a + oa, 1, c, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), false));
                if (!both) q.put(a, 5, c, b(ModGround.POLISHED_VOID_SLATE_WALL.get()));
            }
            if (both && p.onIsland(-2, c) && p.onIsland(3, c)) {
                for (int a = -2; a <= 3; a++) q.put(a, 5, c, a == 0 || a == 1 ? b(Blocks.CRYING_OBSIDIAN) : b(ModGround.POLISHED_VOID_SLATE.get()));
                for (int a = -3; a <= 4; a += 7) q.put(a, 5, c, q.stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), a < 0 ? 1 : -1, 0, true));
                q.put(0, 6, c, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
                q.put(1, 6, c, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
                q.put(-2, 6, c, rod(Direction.UP));
                q.put(3, 6, c, rod(Direction.UP));
            }
            // Low lamp posts out along the avenue.
            for (int a : new int[] {-2, 3}) {
                int lc = end * 9;
                if (a > 0 && !both) continue;
                if (!p.onIsland(a, lc) || !p.onIsland(a, lc + end) || q.taken(a, lc)) continue;
                q.put(a, 0, lc, b(ModGround.POLISHED_VOID_SLATE_WALL.get()));
                q.put(a, 1, lc, rod(Direction.UP));
            }
        }
    }

    // ---- ditch and bank ----

    /**
     * A ditch just inside the rim, a block deep, its floor cobbled void slate and sculk, and outside it a low bank of
     * slabs; both broken by the avenue's causeway and wherever the rim comes too close.
     */
    private static void ditch(Plan q) {
        LatticeGatePiece p = q.p;
        for (int a = -10; a <= 11; a++)
            for (int c = -10; c <= 10; c++) {
                double r = Math.hypot(a - 0.5, c);
                if (r < 7.95 || r > 9.4) continue;
                if (a >= -2 && a <= 3) continue; // the causeway
                if (p.village() && a > 0) continue;
                if (!p.onIsland(a, c) || q.taken(a, c)) continue;
                int oa = outA(a, c), oc = outC(a, c);
                double n = p.rand(a * 37 + c * 53 + 8600);
                if (r < 8.6) {
                    if (!p.onIsland(a + oa, c + oc) || !p.onIsland(a + 2 * oa, c + 2 * oc)) continue; // too near the edge
                    p.put(a, -1, c, Blocks.AIR.defaultBlockState());
                    p.put(a, -2, c, n < 0.35 ? b(Blocks.SCULK) : n < 0.75 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(Blocks.END_STONE));
                    q.take(a, c);
                } else if (n < 0.65 && p.onIsland(a + oa, c + oc)) {
                    p.put(a, 0, c, slab(n < 0.3 ? Blocks.END_STONE_BRICK_SLAB : ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
                    q.take(a, c);
                }
            }
    }

    // ---- fallen lintels ----

    /** Whether a fallen stone may not lie at (a, c): on the avenue (its whole length) or, with a village, on its half. */
    private static boolean offLimits(LatticeGatePiece p, int a, int c) {
        return a >= -2 && a <= 3 || p.village() && a > 0;
    }

    /** A few lintels lying inside the ring where the court has room: a block and a broken step. */
    private static void fallenLintels(Plan q) {
        LatticeGatePiece p = q.p;
        int count = 1 + (int) (p.rand(8700) * 2);
        for (int i = 0; i < count; i++) {
            double ang = p.rand(8710 + i) * Math.PI * 2;
            double d = 5.6 + p.rand(8720 + i) * 0.6;
            int a = (int) Math.round(0.5 + Math.cos(ang) * d), c = (int) Math.round(Math.sin(ang) * d);
            int oa = outA(a, c), oc = outC(a, c);
            int ta = oc, tc = oa; // along the ring
            int a2 = a + ta, c2 = c + tc;
            if (offLimits(p, a, c) || offLimits(p, a2, c2) || offLimits(p, a - ta, c - tc)) continue;
            if (!q.clear(a, c) || !q.clear(a2, c2) || !p.onIsland(a, c) || !p.onIsland(a2, c2)) continue;
            q.put(a, 0, c, b(ModGround.POLISHED_VOID_SLATE.get()));
            q.put(a2, 0, c2, LatticeGateForms.stair(p, ModGround.POLISHED_VOID_SLATE_STAIRS.get(), -ta, -tc, false));
            q.p.put(a - ta, 0, c - tc, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
        }
    }
}
