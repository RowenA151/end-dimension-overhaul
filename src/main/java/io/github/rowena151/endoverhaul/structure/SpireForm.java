package io.github.rowena151.endoverhaul.structure;

import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.OX;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.OZ;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.U0;
import static io.github.rowena151.endoverhaul.structure.SpireBlueprint.U1;
import static io.github.rowena151.endoverhaul.structure.SpireCanvas.*;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Eyrie Spire's body (Round 3): an Eyrie of the First from the dragon age, not a castle. A round, battered root of
 * Void Slate rising into weathered purpur, gripped by dark ribs like the bones of a wing; broken at mid height, its upper
 * tower floating over the break on a slate keel and crowned with a twisted horn that leans with the variant. Windows are
 * slits cut deep into the wall, the perch-side gallery hangs on corbels, and nothing is banded.
 */
final class SpireForm {
    private SpireForm() {}

    /** The lower tower's open interior (round, centred on the origin) and the upper tower's (centred on OX, OZ). */
    static final double CAVITY = 3.45, CAVITY_UP = 2.45;
    /** The horn's first layer and its tip before the needle. */
    static final int HORN0 = U1 + 1, TIP = U1 + 12;

    /** The lower tower's outer radius at height y (tapering from 5.5 to about 4.5). */
    static double lowerR(int y) {
        return 5.5 - .065 * (y - 1);
    }

    /** The battered base: wider toward the rock below y 4. */
    static double baseR(int y) {
        return lowerR(y) + Math.max(0, 4 - y) * .5;
    }

    /** The upper tower bellies out over its keel and draws in under the horn. */
    static double upperR(int y) {
        double f = (y - U0) / (double) (U1 - U0);
        return 4.2 + .7 * Math.sin(f * Math.PI * .8) - .9 * f;
    }

    static double hornR(int y) {
        return 3.7 * Math.pow(Math.max(0, 1 - (y - HORN0) / (double) (TIP - HORN0 + 1)), .8);
    }

    /** Where the horn's axis is at height y: it leans away from the tower's axis as it rises, by variant. */
    static double[] hornAxis(SpireCanvas b, int y) {
        double a = Math.toRadians(new double[] {200, 35, 125}[b.variant]);
        double f = Math.pow(Math.max(0, (y - HORN0) / (double) (TIP - HORN0)), 1.6) * 2.2;
        return new double[] {OX + Math.cos(a) * f, OZ + Math.sin(a) * f};
    }

    /** The lower tower's ribs (degrees, 0 east, 90 toward the perch) and the upper tower's, per variant. */
    private static final double[][] LOWER_RIBS = {{30, 60, 130, 155, 215, 320}, {35, 70, 120, 150, 225, 330}, {40, 115, 145, 210, 315}};
    private static final double[][] UPPER_RIBS = {{40, 140, 215, 320}, {50, 130, 235, 305}, {35, 145, 220, 325}};

    /** Whether angle a (degrees) is in the perch-side gallery's arc. */
    static boolean galleryArc(double a) {
        a = ((a % 360) + 360) % 360;
        return a >= 35 && a <= 145;
    }

    private static int[] ray(double deg, double r, int cx, int cz) {
        double a = Math.toRadians(deg);
        return new int[] {cx + (int) Math.round(Math.cos(a) * r), cz + (int) Math.round(Math.sin(a) * r)};
    }

    /** How high the broken lower wall stands at (x, z): a jagged edge from 11 to 15, well below the floating keel. */
    static int wallTop(SpireCanvas b, int x, int z) {
        double th = Math.atan2(z, x);
        double n = 2.2 * Math.sin(3 * th + b.variant * 1.7) + 2.8 * (b.at(x, 0, z, 40) - .5);
        return (int) Math.max(11, Math.min(15, Math.round(13 + n)));
    }

    // --- the lower tower

    static void lower(SpireCanvas b) {
        for (int y = 1; y <= 17; y++)
            for (int x = -8; x <= 8; x++)
                for (int z = -8; z <= 8; z++) {
                    double d = Math.hypot(x, z);
                    double r = y <= 3 ? baseR(y) : lowerR(y);
                    if (d > r) continue;
                    if (y <= 3) {
                        b.put(d <= CAVITY ? (y == 3 ? floor(x, z) : cobbledSlate()) : b.stone(x, y, z), x, y, z);
                        continue;
                    }
                    if (d <= CAVITY) {
                        if (y == 9) b.put(Math.abs(d - 2.2) < .6 ? tiles() : polishedSlate(), x, y, z);
                        continue;
                    }
                    int top = wallTop(b, x, z);
                    if (y > top) continue;
                    BlockState m = b.stone(x, y, z);
                    if (y == top) {
                        double k = b.at(x, y, z, 41);
                        if (k < .3) m = m.is(net.minecraft.world.level.block.Blocks.PURPUR_BLOCK) || m.is(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR.get())
                                ? crumbledSlab(false) : m.is(slateBricks().getBlock()) || m.is(cobbledSlate().getBlock()) ? slateBrickSlab(false) : esbSlab(false);
                        else if (k > .86) m = crying();
                    }
                    b.put(m, x, y, z);
                }
        // The batter's top edge slopes: stairs (slabs on the diagonals) where the base steps in.
        for (int y = 1; y <= 3; y++)
            for (int x = -8; x <= 8; x++)
                for (int z = -8; z <= 8; z++) {
                    double d = Math.hypot(x, z);
                    if (d > baseR(y) || d <= baseR(y + 1) || b.has(x, y + 1, z)) continue;
                    b.put(diag(x, z) && Math.abs(Math.abs(x) - Math.abs(z)) <= 1 ? slateBrickSlab(false) : slateBrickStairs(inward(x, z), false), x, y, z);
                }
    }

    /** The lower floor's rosette: a crying obsidian breath vent at the centre in spokes of polished slate on tiles. */
    private static BlockState floor(int x, int z) {
        if (x == 0 && z == 0) return crying();
        if (Math.abs(x) + Math.abs(z) == 1) return polishedSlate();
        return (x == 0 || z == 0 || Math.abs(x) == Math.abs(z)) ? polishedSlate() : tiles();
    }

    /** The lower ribs: dark piers gripping the wall from a sloping foot on the rock, the perch side's carrying the gallery. */
    static void lowerRibs(SpireCanvas b) {
        for (double a : LOWER_RIBS[b.variant]) {
            int h = galleryArc(a) ? 9 : 10 + (int) (b.at((int) a, 0, 0, 42) * 5);
            int[] last = null;
            for (int y = 1; y <= h; y++) {
                double r = y <= 3 ? baseR(y) + .6 : lowerR(y) + .95;
                int[] p = ray(a, r, 0, 0), q = ray(a, r - 1, 0, 0);
                b.put(b.rib(p[0], y, p[1]), p[0], y, p[1]);
                if (!b.has(q[0], y, q[1])) b.put(b.rib(q[0], y, q[1]), q[0], y, q[1]);
                if (y <= 6) {
                    // thicker toward the foot: a second block beside it round the wall
                    int[] s = ray(a + 9, r - .3, 0, 0);
                    if (!b.has(s[0], y, s[1]) || Math.hypot(s[0], s[1]) > lowerR(y)) b.put(b.rib(s[0], y, s[1]), s[0], y, s[1]);
                }
                last = p;
            }
            // The foot slopes onto the rock; the top is capped with a stair into the wall.
            for (int y = 1; y <= 3; y++)
                for (double r = baseR(y) - .4; r <= baseR(y) + 1.2; r += .5) {
                    int[] p = ray(a, r, 0, 0);
                    if (b.has(p[0], y, p[1]) && !b.has(p[0], y + 1, p[1]) && Math.hypot(p[0], p[1]) > baseR(y + 1))
                        b.put(slateBrickStairs(inward(p[0], p[1]), false), p[0], y, p[1]);
                }
            if (last != null && !galleryArc(a)) b.put(polishedSlateStairs(inward(last[0], last[1]), false), last[0], h + 1, last[1]);
        }
    }

    /**
     * Breath vents low in the batter: a slate grate over a crying obsidian throat, where the dragon's breath once
     * welled up through the root (the purple drip is its trace).
     */
    static void vents(SpireCanvas b) {
        for (double a : new double[] {100, 190, 350}) {
            int[] o = ray(a, baseR(2) - .4, 0, 0), i = ray(a, baseR(2) - 1.4, 0, 0);
            if (Math.hypot(i[0], i[1]) <= CAVITY) continue;
            b.put(crying(), i[0], 2, i[1]);
            b.put(polishedSlateWall(), o[0], 2, o[1]);
        }
    }

    /** Slit windows cut deep into the lower wall: a pane at the inner face, the outer wall cut back, a sill and a hood. */
    static void lowerSlits(SpireCanvas b) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}};
        for (int[] f : dirs)
            for (int y0 : new int[] {5, 12}) {
                if (f[1] == 1 && y0 == 12) continue; // the gallery's door is above the south slit
                int y1 = y0 + 2;
                int outer = 0;
                for (int y = y0; y <= y1; y++) {
                    boolean inner = true;
                    for (int d = 3; d <= 6; d++) {
                        int x = f[0] * d, z = f[1] * d;
                        double r = Math.hypot(x, z);
                        if (r <= CAVITY || r > lowerR(y) || y > wallTop(b, x, z)) continue;
                        if (inner) {
                            b.put(pane(), x, y, z);
                            inner = false;
                        } else b.del(x, y, z);
                        outer = Math.max(outer, d);
                    }
                }
                if (outer > 4) {
                    Direction in = toward(-f[0], -f[1]);
                    b.put(slateBrickStairs(in, false), f[0] * outer, y0 - 1, f[1] * outer);
                    b.put(slateBrickStairs(in, true), f[0] * outer, y1 + 1, f[1] * outer);
                }
            }
    }

    /**
     * The door toward the portal: a deep pointed arch cut through the battered wall, framed by pale jambs proud of it
     * with crying obsidian set in them and a sloping hood.
     */
    static void door(SpireCanvas b) {
        for (int z = -6; z <= -3; z++)
            for (int x = -1; x <= 1; x++)
                for (int y = 4; y <= 6; y++) b.del(x, y, z);
        for (int z = -5; z <= -4; z++) {
            b.put(polishedSlateStairs(Direction.WEST, true), -1, 6, z);
            b.put(polishedSlateStairs(Direction.EAST, true), 1, 6, z);
            b.put(polishedSlate(), 0, 7, z);
        }
        b.put(polishedSlate(), 0, 3, -4);
        b.put(polishedSlate(), 0, 3, -5);
        for (int x : new int[] {-2, 2}) {
            for (int y = 3; y <= 7; y++) b.put(y == 5 ? crying() : y == 3 ? slateBricks() : y == 7 ? carvedBricks() : esb(), x, y, -6);
            b.put(polishedSlateStairs(x < 0 ? Direction.EAST : Direction.WEST, true), x / 2, 7, -6);
        }
        b.put(crying(), 0, 8, -6);
        b.put(polishedSlateSlab(true), 0, 7, -6);
        for (int x = -3; x <= 3; x++) {
            int y = 8 + (x == 0 ? 1 : 0) - (Math.abs(x) == 3 ? 1 : 0);
            if (x != 0) b.put(esbStairs(Direction.SOUTH, false), x, y, -6);
        }
        b.put(esbStairs(Direction.SOUTH, false), 0, 9, -6);
        b.put(rod(Direction.DOWN), 0, 6, -6);
    }

    /** The perch-side gallery: a walk round the wall on two steps of corbels, railed, opening onto the broken bridge. */
    static void gallery(SpireCanvas b) {
        double r = lowerR(10);
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++) {
                double d = Math.hypot(x, z), a = Math.toDegrees(Math.atan2(z, x));
                if (d <= r || d > r + 2.5 || !galleryArc(a)) continue;
                boolean outer = d > r + 1.5;
                b.put(slateBrickSlab(false), x, 10, z);
                if (outer) {
                    b.put(polishedSlateStairs(inward(x, z), true), x, 9, z);
                    if (!(Math.abs(x) <= 1 && z > 0)) b.put(slateWall(), x, 11, z);
                } else {
                    b.put(slateBricks(), x, 9, z);
                    b.put(polishedSlateStairs(inward(x, z), true), x, 8, z);
                }
            }
        // lamp posts at the gallery's ends
        for (double a : new double[] {37, 143}) {
            int[] p = ray(a, r + 2, 0, 0);
            b.put(slateWall(), p[0], 11, p[1]);
            b.put(slateWall(), p[0], 12, p[1]);
            b.put(rod(Direction.UP), p[0], 13, p[1]);
        }
        // the door out of the mid floor
        for (int x = -1; x <= 1; x++)
            for (int y = 10; y <= 12; y++) b.del(x, y, 4);
        b.put(polishedSlateStairs(Direction.EAST, true), -1, 12, 4);
        b.put(polishedSlateStairs(Direction.WEST, true), 1, 12, 4);
    }

    // --- the upper tower, its keel and the horn

    static void upper(SpireCanvas b) {
        for (int y = U0 - 3; y <= U1; y++)
            for (int x = -5; x <= 5; x++)
                for (int z = -5; z <= 5; z++) {
                    int ax = OX + x, az = OZ + z;
                    double d = Math.hypot(x, z);
                    if (y < U0) {
                        // the keel: a hollow cone of slate hanging under the floor, round the lift's column
                        double kr = y == U0 - 1 ? 3.6 : y == U0 - 2 ? 2.7 : 1.9;
                        if (d > kr || d <= 1.2) continue;
                        if (y < U0 - 1 && b.at(ax, y, az, 43) < (y == U0 - 2 ? .25 : .5)) continue;
                        b.put(b.rib(ax, y, az), ax, y, az);
                        continue;
                    }
                    double r = upperR(y);
                    if (d > r) continue;
                    if (y == U0) b.put(d <= CAVITY_UP ? (Math.abs(x) == 1 && Math.abs(z) == 1 ? crying() : polishedSlate()) : b.stone(ax, y, az), ax, y, az);
                    else if (y == U1 || d > CAVITY_UP) b.put(b.stone(ax, y, az), ax, y, az);
                }
        // Slit windows east and toward the portal, a sill and a hood; the west has the pod's door, the south a mural.
        for (int[] f : new int[][] {{1, 0}, {0, -1}}) {
            int outer = 0;
            for (int y = 23; y <= 24; y++) {
                boolean inner = true;
                for (int d = 2; d <= 5; d++) {
                    double r = d;
                    if (r <= CAVITY_UP || r > upperR(y)) continue;
                    int x = OX + f[0] * d, z = OZ + f[1] * d;
                    if (inner) {
                        b.put(pane(), x, y, z);
                        inner = false;
                    } else b.del(x, y, z);
                    outer = Math.max(outer, d);
                }
            }
            Direction in = toward(-f[0], -f[1]);
            b.put(slateBrickStairs(in, false), OX + f[0] * outer, 22, OZ + f[1] * outer);
            b.put(slateBrickStairs(in, true), OX + f[0] * outer, 25, OZ + f[1] * outer);
        }
        // Ribs up the upper tower from the keel, ending in thorns round the horn's foot.
        for (double a : UPPER_RIBS[b.variant]) {
            for (int y = U0 - 1; y <= HORN0; y++) {
                double r = y < U0 ? 3.6 : y <= U1 ? upperR(y) + .95 : hornR(y) + .95;
                int[] p = ray(a, r, OX, OZ);
                b.put(b.rib(p[0], y, p[1]), p[0], y, p[1]);
            }
            if (a < 150 || a > 255 || b.variant == 1) spine(b, a);
            int[] p = ray(a, hornR(HORN0) + 1.9, OX, OZ);
            b.put(b.rib(p[0], HORN0, p[1]), p[0], HORN0, p[1]);
            b.put(polishedSlateWall(), p[0], HORN0 + 1, p[1]);
            b.put(rod(Direction.UP), p[0], HORN0 + 2, p[1]);
        }
    }

    /** A dragon's spine off the upper tower's belly: it juts out from a rib and sweeps up, ending in an End Rod. */
    private static void spine(SpireCanvas b, double a) {
        double r0 = upperR(22) + .95;
        double[][] path = {{0, 22}, {1, 22}, {2, 23}, {2.8, 24}, {3.4, 25.5}, {3.8, 27}, {4, 28.5}};
        int[] prev = null;
        for (int i = 0; i < path.length; i++) {
            int[] p = ray(a, r0 + path[i][0], OX, OZ);
            int y = (int) Math.round(path[i][1]);
            if (prev != null && prev[2] < y - 1) b.put(b.rib(prev[0], y - 1, prev[1]), prev[0], y - 1, prev[1]); // keep it joined
            boolean last = i == path.length - 1;
            b.put(last ? polishedSlateWall() : i >= path.length - 3 && b.at(p[0], y, p[1], 46) < .5 ? obsidian() : b.rib(p[0], y, p[1]), p[0], y, p[1]);
            if (last) b.put(rod(Direction.UP), p[0], y + 1, p[1]);
            prev = new int[] {p[0], p[1], y};
        }
        // a corbel under its root
        int[] p = ray(a, r0 + 1, OX, OZ);
        b.put(polishedSlateStairs(toward(OX - p[0] == 0 ? 0 : Integer.signum(OX - p[0]), OX - p[0] == 0 ? Integer.signum(OZ - p[1]) : 0), true), p[0], 21, p[1]);
    }

    /**
     * The crown: a horn of purpur twisted with two dark slate grooves, bulging over the tower on a ring of corbels and
     * leaning as it tapers to an obsidian tip, glowing cyan eyes in it. Variant 1 carries a taller needle, variant 2
     * is snapped, its tip hanging above the stump.
     */
    static void crown(SpireCanvas b) {
        // corbels under the horn's overhang
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = Math.hypot(x, z);
                if (d > upperR(U1) && d <= hornR(HORN0) && !b.has(OX + x, U1, OZ + z)) b.put(slateBrickStairs(inward(x, z), true), OX + x, U1, OZ + z);
            }
        java.util.Map<Long, BlockState> horn = new java.util.LinkedHashMap<>();
        for (int y = HORN0; y <= TIP; y++) {
            double[] c = hornAxis(b, y);
            double r = hornR(y);
            int cx = (int) Math.round(c[0]), cz = (int) Math.round(c[1]);
            for (int x = cx - 5; x <= cx + 5; x++)
                for (int z = cz - 5; z <= cz + 5; z++) {
                    double d = Math.hypot(x - c[0], z - c[1]);
                    if (d > r + .25 && !(x == cx && z == cz)) continue;
                    BlockState m;
                    if (y >= TIP - 1) m = y == TIP ? crying() : obsidian();
                    else if (y >= TIP - 3) m = b.at(x, y, z, 44) < .5 ? obsidian() : b.rib(x, y, z);
                    else {
                        double phi = Math.atan2(z - c[1], x - c[0]) - .45 * (y - HORN0) + b.variant;
                        double g = ((phi % Math.PI) + Math.PI) % Math.PI;
                        m = d > r - 1.2 && g < 1.05 ? b.rib(x, y, z) : b.stone(x, y - 6, z);
                    }
                    horn.put(net.minecraft.core.BlockPos.asLong(x, y, z), m);
                }
        }
        // the eyes: froglights in the horn's face toward the portal and the sides
        for (double a : new double[] {270, 20, 160}) {
            double[] c = hornAxis(b, HORN0 + 2);
            int[] p = ray(a, hornR(HORN0 + 2) - .2, (int) Math.round(c[0]), (int) Math.round(c[1]));
            horn.put(net.minecraft.core.BlockPos.asLong(p[0], HORN0 + 2, p[1]), eye());
        }
        // Smooth the taper: an edge block with nothing above it becomes a stair of its own stone, rising to the axis.
        for (var e : new java.util.ArrayList<>(horn.entrySet())) {
            long k = e.getKey();
            int x = net.minecraft.core.BlockPos.getX(k), y = net.minecraft.core.BlockPos.getY(k), z = net.minecraft.core.BlockPos.getZ(k);
            if (y >= TIP - 1 || horn.containsKey(net.minecraft.core.BlockPos.asLong(x, y + 1, z))) continue;
            double[] c = hornAxis(b, y);
            int dx = (int) Math.round(c[0]) - x, dz = (int) Math.round(c[1]) - z;
            if (dx == 0 && dz == 0) continue;
            BlockState st = stairOf(e.getValue(), Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH));
            if (st != null) e.setValue(st);
        }
        int snap = TIP - 5;
        double[] tipAxis = hornAxis(b, TIP);
        int tx = (int) Math.round(tipAxis[0]), tz = (int) Math.round(tipAxis[1]);
        for (var e : horn.entrySet()) {
            int x = net.minecraft.core.BlockPos.getX(e.getKey()), y = net.minecraft.core.BlockPos.getY(e.getKey()), z = net.minecraft.core.BlockPos.getZ(e.getKey());
            if (b.variant == 2 && y >= snap) {
                // the snapped tip hangs three blocks above the stump, drifted off its axis
                b.put(e.getValue(), x + 1, y + 3, z - 1);
                continue;
            }
            if (b.variant == 2 && y == snap - 1 && b.at(x, y, z, 45) < .45) {
                b.put(crumbledSlab(false), x, y, z);
                continue;
            }
            b.put(e.getValue(), x, y, z);
        }
        switch (b.variant) {
            case 1 -> {
                b.put(obsidian(), tx, TIP + 1, tz);
                b.put(crying(), tx, TIP + 2, tz);
                for (int y = TIP + 3; y <= TIP + 6; y++) b.put(rod(Direction.UP), tx, y, tz);
            }
            case 2 -> b.put(rod(Direction.UP), tx + 1, TIP + 4, tz - 1);
            default -> {
                for (int y = TIP + 1; y <= TIP + 3; y++) b.put(rod(Direction.UP), tx, y, tz);
            }
        }
    }

    // --- the back (toward the perch): as worked as the front (weak spots 2026-12-18: "the back is plain")

    /**
     * The perch-side facade: two stepped buttresses under the gallery flanking the bridge, slits cut through the lower
     * wall either side, the upper tower banded in Void Slate across its back with a row of slits over the mural, a
     * broken balcony on corbels hanging off it (its fallen pieces on the gallery below), and a corbelled bartizan with a
     * slate cone breaking the upper tower's outline. Never on the bridge's lane or toward the pod.
     */
    static void back(SpireCanvas b) {
        // Buttresses: stepping in as they rise, each step capped with a stair, merging into the gallery's corbels.
        double[] bAngles = new double[][] {{58, 122}, {55, 125}, {62, 118}}[b.variant];
        for (double a : bAngles)
            for (int y = 1; y <= 8; y++) {
                double out = y <= 3 ? 3.2 : y <= 5 ? 2.2 : 1.2;
                double r0 = (y <= 3 ? baseR(y) : lowerR(y)) - 0.6;
                for (double r = r0; r <= lowerR(y) + out; r += 0.5)
                    for (double side : new double[] {-5, 5}) {
                        int[] p = ray(a + side * 6.0 / Math.max(5, r), r, 0, 0);
                        if (Math.hypot(p[0], p[1]) <= CAVITY + 0.6) continue;
                        b.put(b.rib(p[0], y, p[1]).is(net.minecraft.world.level.block.Blocks.OBSIDIAN) ? slateBricks() : b.rib(p[0], y, p[1]), p[0], y, p[1]);
                    }
                // the step's cap where the buttress draws in above
                if (y == 3 || y == 5) {
                    double capR = lowerR(y) + (y == 3 ? 2.7 : 1.7);
                    for (double side : new double[] {-5, 5}) {
                        int[] p = ray(a + side * 6.0 / Math.max(5, capR), capR, 0, 0);
                        b.put(slateBrickStairs(inward(p[0], p[1]), false), p[0], y + 1, p[1]);
                    }
                }
            }
        // Slits through the lower wall between the buttresses and the gallery's ends, a sill and a hood each.
        for (double a : new double[] {35, 145})
            for (int y = 4; y <= 6; y++) {
                boolean inner = true;
                for (double d = CAVITY + 0.3; d <= lowerR(y) + 0.6; d += 0.5) {
                    int[] p = ray(a, d, 0, 0);
                    if (!b.has(p[0], y, p[1])) continue;
                    if (inner) {
                        b.put(pane(), p[0], y, p[1]);
                        inner = false;
                    } else b.del(p[0], y, p[1]);
                }
                if (y == 4 || y == 6) {
                    int[] o = ray(a, lowerR(y) + 0.9, 0, 0);
                    b.put(slateBrickStairs(inward(o[0], o[1]), y == 6), o[0], y == 4 ? 3 : 7, o[1]);
                }
            }
        // Bands of Void Slate across the upper tower's back, and a cornice under the lower one.
        for (int y : new int[] {U0 + 2, U0 + 7})
            for (int x = -5; x <= 5; x++)
                for (int z = 0; z <= 5; z++) {
                    double d = Math.hypot(x, z), deg = Math.toDegrees(Math.atan2(z, x));
                    if (deg < 12 || deg > 168 || d <= CAVITY_UP || d > upperR(y)) continue;
                    BlockState m = b.get(OX + x, y, OZ + z);
                    if (m != null && (m.is(net.minecraft.world.level.block.Blocks.PURPUR_BLOCK) || m.is(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR.get())))
                        b.put(y == U0 + 2 ? slateBricks() : polishedSlate(), OX + x, y, OZ + z);
                    if (d > upperR(y) - 1) {
                        int[] c = ray(deg, upperR(y) + 1.0, OX, OZ);
                        if (!b.has(c[0], y - 1, c[1])) b.put(slateBrickStairs(inward(c[0] - OX, c[1] - OZ), true), c[0], y - 1, c[1]);
                    }
                }
        // A row of slits over the mural.
        for (double a : new double[] {62, 90, 118})
            for (int y = U0 + 7 + 1; y <= U0 + 8; y++) {
                boolean inner = true;
                for (double d = CAVITY_UP + 0.3; d <= upperR(y) + 0.6; d += 0.5) {
                    int[] p = ray(a, d, OX, OZ);
                    if (!b.has(p[0], y, p[1])) continue;
                    if (inner) {
                        b.put(pane(), p[0], y, p[1]);
                        inner = false;
                    } else b.del(p[0], y, p[1]);
                }
            }
        // The broken balcony: a slab deck three deep on two steps of corbels off the back, railed, its east end fallen
        // away (a stub left), Driftvine hanging from under it and its fallen pieces on the gallery and the rock below.
        int by = U0 + 3, bz0 = OZ + (int) Math.round(upperR(by));
        for (int x = -3; x <= 3; x++)
            for (int dz = 1; dz <= 3; dz++) {
                int z = bz0 + dz;
                if (x >= 2 || (x == 1 && dz >= 2) || (x == 0 && dz == 3)) continue; // the broken end
                b.put(slateBrickSlab(true), OX + x, by - 1, z);
                if (dz == 1) b.put(polishedSlateStairs(Direction.NORTH, true), OX + x, by - 2, z);
                if (dz == 2 && (x + 3) % 3 == 0) b.put(slateBrickStairs(Direction.NORTH, true), OX + x, by - 2, z);
                if (dz == 3 || (x == -3 && dz > 1)) b.put(slateWall(), OX + x, by, z);
                else if (b.at(x, by, z, 61) < .45) b.put(moss(), OX + x, by, z);
            }
        b.put(polishedSlateStairs(Direction.NORTH, true), OX - 3, by - 3, bz0 + 1); // the corbels' foot
        b.put(polishedSlateStairs(Direction.NORTH, true), OX, by - 3, bz0 + 1);
        b.put(crumbledSlab(false), OX + 2, by - 1, bz0 + 1); // a stub of the fallen end
        b.put(rod(Direction.UP), OX - 3, by + 1, bz0 + 3);
        BlockState vine = io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE_PLANT.get().defaultBlockState();
        BlockState vineTip = io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE.get().defaultBlockState();
        for (int[] v : new int[][] {{-2, 3, 4}, {-1, 2, 6}, {-1, 3, 3}}) {
            int vx = OX + v[0], vz = bz0 + v[1];
            for (int d = 1; d < v[2]; d++) b.put(vine, vx, by - 1 - d, vz);
            b.put(vineTip, vx, by - 1 - v[2], vz);
        }
        // its fallen pieces lie on the gallery and the rock below
        b.put(cobbledSlate(), 3, 11, 6);
        b.put(slateBrickSlab(false), 4, 11, 5);
        b.put(crumbledSlab(false), 5, 4, 7);
        // Rubble at the back's foot: a fallen chunk of wall and broken slabs on the rock, a toppled purpur pillar.
        for (double a : new double[] {75, 100, 140}) {
            int[] p = ray(a, baseR(1) + 1.6, 0, 0);
            int y = 0;
            while (y < 6 && b.has(p[0], y + 1, p[1])) y++;
            if (y >= 6 || !b.has(p[0], y, p[1])) continue;
            b.put(b.at(p[0], y, p[1], 62) < .5 ? cobbledSlate() : crumbled(), p[0], y + 1, p[1]);
            int[] q = ray(a + 7, baseR(1) + 2.4, 0, 0);
            if (!b.has(q[0], y + 1, q[1])) b.put(slateBrickSlab(false), q[0], y + 1, q[1]);
        }
        // A bartizan off the upper tower's back quarter: corbelled out, a slate cone and a rod over the roof line.
        double ta = new double[] {45, 135, 45}[b.variant];
        int[] t = ray(ta, upperR(U1 - 3) + 1.4, OX, OZ);
        for (int y = U1 - 6; y <= U1 + 5; y++) {
            double tr = y < U1 - 4 ? 0.6 + (y - (U1 - 6)) * 0.5 : y <= U1 + 1 ? 1.6 : 1.6 - (y - (U1 + 1)) * 0.42;
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) {
                    double d = Math.hypot(x, z);
                    if (d > tr + 0.2) continue;
                    BlockState m;
                    if (y < U1 - 4) m = d > tr - 0.8 ? slateBrickStairs(inward(x, z), true) : b.rib(t[0] + x, y, t[1] + z);
                    else if (y <= U1 + 1) m = y == U1 - 1 && d > 1 && (x == 0 || z == 0) ? pane() : y == U1 + 1 ? polishedSlate() : b.stone(t[0] + x, y + 6, t[1] + z);
                    else m = d > tr - 0.6 && tr > 0.5 ? slateBrickStairs(inward(x, z), false) : slateBricks();
                    b.put(m, t[0] + x, y, t[1] + z);
                }
        }
        b.put(polishedSlateWall(), t[0], U1 + 6, t[1]);
        b.put(rod(Direction.UP), t[0], U1 + 7, t[1]);
    }

    /** The lower tower's top, for the overgrowth and the chorus bursting from the break. */
    static int lowerTopAt(SpireCanvas b, int x, int z) {
        for (int y = 17; y >= 0; y--)
            if (b.has(x, y, z)) return y;
        return -1;
    }
}
