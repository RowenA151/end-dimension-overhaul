package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;

/**
 * The Stranded Ship (docs/22, docs/23): an End Ship that steered by a mooring's lamp after its stone had slipped, and ran up on an
 * islet. It lies bow up and heeled over with its side torn open; what it carried was thrown out to lighten it, its anchor
 * hangs from the stern over nothing. Laid in the ship's own coordinates, much as a city's: {@code x} across with the hole at the
 * positive side, {@code y} up from the keel (hold's floor 2, deck 7, cabin's floor 5), {@code z} from the bow at 0 to the stern at 28.
 */
public final class SkyShipwreck {
    /** How far it has heeled over and how far its bow has ridden up, blocks a block. */
    private static final double HEEL = 0.14, PITCH = 0.13;
    /** The hull's half width, first and last block along, for each course up to the deck. */
    private static final int[] BEAM = {0, 1, 3, 3, 4, 4, 4, 4}, FROM = {12, 12, 8, 7, 6, 6, 6, 7}, TO = {24, 25, 26, 26, 26, 26, 26, 26};
    private static final int MID = 14, DECK = 7, KEEL = 2, MAST = 22, YARD = 18;
    /** The sail's half widths from the yard down: a moth's two wings, as on a city's ship. */
    private static final int[] WING = {5, 5, 5, 4, 2, 4, 4, 3};

    private final SkyRuins.Ruin r;
    private final SkyVolume v;
    /** The way toward its islet, one of the four; and which way along it lies its bow. */
    private final int ax, az, bow;

    SkyShipwreck(SkyRuins.Ruin r, SkyVolume v, int ax, int az) {
        this.r = r;
        this.v = v;
        this.ax = ax;
        this.az = az;
        bow = bow(r, ax, az);
    }

    /** The bow lies on the side its islet is on, where the ground is. */
    private static int bow(SkyRuins.Ruin r, int ax, int az) {
        double c = Math.sin(r.toward()) * ax - Math.cos(r.toward()) * az;
        return Math.abs(c) > 0.1 ? (int) Math.signum(c) : SkyLayout.unit(SkyLayout.mix(r.seed() + 3001)) < 0.5 ? 1 : -1;
    }

    /** Where in the world a point aboard lies, {x, y, z}, from the ship's own coordinates (for the tour's camera). */
    public static double[] at(SkyRuins.Ruin r, double x, double y, double z) {
        int[] w = SkyRuins.way(r);
        double a = x - (y - 4) * HEEL, f = MID - z - (y - 4) * PITCH, h = y - KEEL + x * HEEL + (MID - z) * PITCH;
        int b = bow(r, w[0], w[1]);
        return new double[] {r.x() + 0.5 + a * w[0] - f * b * w[1], r.ground() + h, r.z() + 0.5 + a * w[1] + f * b * w[0]};
    }

    /** The block that point falls in. */
    static int[] cell(SkyRuins.Ruin r, int x, int y, int z) {
        int[] w = SkyRuins.way(r);
        int a = across(x, y), f = along(y, z) * bow(r, w[0], w[1]);
        return new int[] {r.x() + a * w[0] - f * w[1], r.ground() + up(x, y, z), r.z() + a * w[1] + f * w[0]};
    }

    private double u(int k) {
        return SkyLayout.unit(SkyLayout.mix(r.seed() + 3000 + k));
    }

    private double n(int k, double x, double z) {
        return SkyShapes.noise(r.seed() + k * 7919L, x, z);
    }

    // ---- from the ship's coordinates to the ground's ----

    /** Ground coordinates: {@code a} toward the islet, {@code f} toward the bow, {@code h} over the ground. */
    private void land(int a, int h, int f, Mat m) {
        v.set(a * ax - f * bow * az, h, a * az + f * bow * ax, m);
    }

    private Mat onLand(int a, int h, int f) {
        return v.get(a * ax - f * bow * az, h, a * az + f * bow * ax);
    }

    private static int across(int x, int y) {
        return x - (int) Math.round((y - 4) * HEEL);
    }

    private static int along(int y, int z) {
        return MID - z - (int) Math.round((y - 4) * PITCH - 0.15); // never slips a block at the same course as across() does, or a course would hang by its corners
    }

    private static int up(int x, int y, int z) {
        return y - KEEL + (int) Math.round(x * HEEL) + (int) Math.round((MID - z) * PITCH);
    }

    private void put(int x, int y, int z, Mat m) {
        land(across(x, y), up(x, y, z), along(y, z), m);
    }

    private Mat look(int x, int y, int z) {
        return onLand(across(x, y), up(x, y, z), along(y, z));
    }

    /** One of four materials named for the way they face: that of (toward the islet, toward the bow). */
    private Mat facing(String name, int a, int f) {
        int x = a * ax - f * bow * az, z = a * az + f * bow * ax;
        return Mat.valueOf(name + (x > 0 ? "_EAST" : x < 0 ? "_WEST" : z > 0 ? "_SOUTH" : "_NORTH"));
    }

    // ---- the ship ----

    /** The hull's half width at course {@code y}, {@code z} from the bow; -1 where there is none. */
    private static int half(int y, int z) {
        if (y < 0 || y > DECK || z > TO[y]) return -1;
        int s = z - FROM[y];
        return s < 0 ? -1 : Math.min(BEAM[y], s < 3 ? s : s < 4 ? 2 : s < 6 ? 3 : 4);
    }

    private static boolean in(int x, int y, int z) {
        return Math.abs(x) <= half(y, z);
    }

    void lay() {
        ground();
        hull();
        cabin();
        rig();
        breach();
        hold();
        ashore();
    }

    private Mat purpur(int x, int y, int z) {
        double worn = n(10, (x + z) / 2.6 + 50, y / 2.6 + 50) + (y < 3 ? 0.12 : 0); // worst where it scraped over the rock
        return worn > 0.7 ? Mat.CRUMBLED_PURPUR : Mat.PURPUR;
    }

    private Mat brick(int x, int y, int z) {
        return n(13, (x + z) / 2.4 + 50, y / 2.4 + 50) > 0.62 ? Mat.CRACKED_BRICKS : Mat.END_STONE_BRICKS;
    }

    /** Where the way from its islet comes in, in ground coordinates. */
    private double doorA() {
        return 7 * (Math.cos(r.toward()) * ax + Math.sin(r.toward()) * az);
    }

    private double doorF() {
        return 7 * bow * (Math.sin(r.toward()) * ax - Math.cos(r.toward()) * az);
    }

    /** A timber lying across the ship, or along it. */
    private Mat beam(boolean across) {
        return across == (ax != 0) ? Mat.PURPUR_BEAM_X : Mat.PURPUR_BEAM_Z;
    }

    /** What it ran up on: longer than it is broad, from under the bow to amidships, so that the stern hangs out over nothing. The bow has heaped it up. */
    private void ground() {
        double doorA = doorA(), doorF = doorF();
        for (int a = -13; a <= 13; a++)
            for (int f = -9; f <= 17; f++) {
                double x = a / 11.0, z = (f - 4.5) / 10.5, b = Math.atan2(z, x), t = Math.hypot(x, z) / (0.86 + 0.34 * n(1, 3 + 2.2 * Math.cos(b), 3 + 2.2 * Math.sin(b)));
                if (t > 1 || Math.hypot(a, f) > 17) continue;
                int top = t > 0.86 ? -1 : 0, low = top - 1 - (int) Math.round(11 * Math.pow(1 - t, 1.1) * (0.55 + 0.8 * n(3, a / 2.8 + 40, f / 2.8 + 40)));
                for (int h = low; h <= top; h++) land(a, h, f, h == -4 || h < -8 ? Mat.VOID_SLATE : Mat.END_STONE);
                if (t > 0.5 && t < 0.86 && n(4, a / 3.5 + 40, f / 3.5 + 40) > 0.72) land(a, top, f, Mat.BREATH_MOSS);
                // earth the bow pushed up before it and to both sides
                double off = 9;
                for (int q = 5; q <= 12; q++) if (half(4, q) >= 0) off = Math.min(off, Math.hypot(Math.max(0, Math.abs(a) - half(4, q)), MID - q - f));
                if (Math.hypot(a - doorA, f - doorF) < 2.2) continue; // none on the way in
                for (int h = 1; f > 3 && t < 0.86 && h <= Math.round(2.7 * (1 - off / 3.6)); h++) land(a, h, f, n(5, a / 1.7 + 40, f / 1.7 + 40) > 0.6 ? Mat.END_COBBLE : Mat.END_STONE);
            }
    }

    private void hull() {
        for (int z = 6; z <= 26; z++)
            for (int y = 0; y <= DECK; y++)
                for (int x = -4; x <= 4; x++) {
                    if (!in(x, y, z)) continue;
                    boolean side = !in(x - 1, y, z) || !in(x + 1, y, z) || !in(x, y, z - 1) || !in(x, y, z + 1);
                    if (!side && y > 2 && y < DECK) put(x, y, z, null);
                    else put(x, y, z, y == 0 ? beam(false) : side && y == DECK ? brick(x, y, z) : purpur(x, y, z)); // a course of brick round the deck's edge, as on the cities' floors
                }
        // the bulwark round the deck, and the beak with its figurehead
        for (int z = 7; z < 20; z++)
            for (int x = -4; x <= 4; x++)
                if (in(x, DECK, z) && (!in(x - 1, DECK, z) || !in(x + 1, DECK, z) || !in(x, DECK, z - 1))) put(x, 8, z, z % 3 == 1 ? Mat.PURPUR : Mat.PURPUR_SLAB);
        for (int z = 1; z <= 6; z++) put(0, DECK, z, purpur(0, DECK, z));
        put(0, 8, 1, Mat.PURPUR);
        put(0, 8, 0, facing("HEAD", 0, 1));
    }

    /** The cabin aft: a floor three over the hold's, steps up to it under an open hatch, a deck over it and the lamp by the chart table still burning. */
    private void cabin() {
        for (int z = 20; z <= 26; z++)
            for (int x = -4; x <= 4; x++) {
                boolean wall = Math.abs(x) == 4 || z == 26 || z == 20;
                for (int y = 3; y <= 8; y++) {
                    if (y <= 4 && !wall) continue;
                    boolean post = Math.abs(x) == 4 && (z == 20 || z == 26), pane = y == 7 && (z == 26 && Math.abs(x) % 3 != 0 || Math.abs(x) == 4 && (z == 22 || z == 24));
                    if (y == 3 && Math.abs(x) == 4) continue;
                    put(x, y, z, y == 5 ? purpur(x, y, z) : !wall ? null : post ? Mat.PURPUR_PILLAR : pane ? u(100 + x * 7 + z) < 0.3 ? null : Mat.MAGENTA_GLASS : y < 5 ? purpur(x, y, z) : brick(x, y, z));
                }
            }
        for (int z = 19; z <= 28; z++)
            for (int x = -5; x <= 5; x++) {
                boolean edge = Math.abs(x) == 5 || z == 28;
                put(x, 9, z, edge ? Mat.PURPUR_SLAB : purpur(x, 9, z));
                if (edge && (z > 19 && z % 4 == 0 || z == 28 && Math.abs(x) % 5 == 0)) put(x, 9, z, Mat.PURPUR);
            }
        for (int x = -5; x <= 5; x += 10)
            for (int z = 20; z <= 28; z += 8) {
                put(x, 10, z, Mat.BRICK_POST);
                put(x, 11, z, Mat.END_ROD);
            }
        // the way up from the hold: under an open hatch, on through the cabin's door or by one more step on deck
        for (int z = 17; z <= 19; z++) for (int x = -1; x <= 1; x++) for (int y = 3; y <= 8; y++) put(x, y, z, y <= z - 14 ? purpur(x, y, z) : null);
        for (int y = 7; y <= 8; y++) put(2, y, 19, null);
        put(2, 6, 19, Mat.PURPUR);
        for (int x = 0; x <= 1; x++) for (int y = 6; y <= 8; y++) put(x, y, 20, y == 8 ? Mat.END_STONE_BRICKS : null);
        for (int x = -1; x <= 2; x++) put(x, 9, 19, null); // head room over the steps
        put(-3, 8, 18, Mat.PURPUR); // and up on the after deck
        put(0, 6, 25, r.vault() ? facing("SHIP_VAULT", 0, 1) : Mat.RUIN_URN);
        put(-3, 6, 24, Mat.END_STONE_BRICKS);
        put(-3, 7, 24, Mat.END_ROD);
        put(-3, 6, 23, Mat.PURPUR_SLAB);
        put(3, 6, 25, Mat.SHELF_CRYSTAL);
    }

    private void rig() {
        for (int y = 3; y <= MAST; y++) put(0, y, 14, Mat.PURPUR_PILLAR);
        put(0, MAST + 1, 14, Mat.END_ROD);
        int gone = u(60) < 0.5 ? 1 : -1; // one arm of the yard has come down
        for (int x = -5; x <= 5; x++) if (x * gone < 4) put(x, YARD, 13, beam(true));
        boolean sailX = ax != 0;
        for (int i = 0; i < WING.length; i++)
            for (int x = -WING[i]; x <= WING[i]; x++) {
                int y = YARD - 1 - i;
                // it hangs in rags, each from what is over it
                if (x * gone >= 4 || SkyLayout.unit(SkyLayout.hash(r.seed(), x, i, 77)) < 0.1 + 0.05 * i || look(x, y + 1, 13) == null) continue;
                boolean rim = Math.abs(x) == WING[i] || i == WING.length - 1;
                put(x, y, 13, rim ? sailX ? Mat.PINK_PANE_X : Mat.PINK_PANE_Z : sailX ? Mat.MAGENTA_PANE_X : Mat.MAGENTA_PANE_Z);
            }
        // the spar that came down lies on deck
        for (int z = 10; z <= 15; z++) if (in(-2, DECK, z)) put(-2, 8, z, beam(false));
        // its anchor, let go from the stern to hold it there
        int f = along(5, 27), h = up(0, 5, 27), length = 9 + (int) (u(61) * 5);
        land(0, h, f, Mat.PURPUR);
        for (int k = 1; k <= length; k++) land(0, h - k, f, Mat.CHAIN);
        for (int k = -1; k <= 1; k++) land(k, h - length - 1, f, Mat.END_STONE_BRICKS);
    }

    /** The side the rock opened: broken plating round a hole one walks in by from the ground. */
    private void breach() {
        for (int z = 11; z <= 18; z++)
            for (int y = 3; y <= 6; y++)
                for (int x = 3; x <= 4; x++) {
                    double q = Math.hypot((z - 14.5) / 2.7, (y - 4) / 2.4) + 0.5 * (n(20, z / 1.7 + 40, y / 1.7 + 40) - 0.5);
                    if (q < 1 || y < 6 && z > 13 && z < 16) put(x, y, z, look(x, y, z) != null && z > 15 && y <= z - 12 ? Mat.END_COBBLE : null); // somebody has begun to wall it up, from its after corner
                    else if (q < 1.5 && look(x, y, z) != null) put(x, y, z, Mat.CRUMBLED_PURPUR);
                }
    }

    /** What is left in the hold: the cocoons its wings came out of, every one open and empty; and the place of one who had no wings and stayed. */
    private void hold() {
        for (int z : new int[] {12, 13, 15, 16, 18})
            for (int x = -3; x <= 3; x += 6)
                if (onLand(across(x, 5) + x / 3, up(x, 5, z), along(5, z)) != null && look(x, 5, z) == null) put(x, 5, z, facing("HUSK", x < 0 ? 1 : -1, 0));
        for (int z = 9; z <= 12; z++) for (int x = -1; x <= 1; x++) if (in(x, 2, z) && Math.hypot(x, z - 9.5) < 2.2) put(x, 2, z, Mat.SCULK);
        put(0, 3, 9, Mat.CHISELED_BRICKS);
        int[][] urns = {{-1, 10}, {2, 18}, {1, 10}, {-2, 18}};
        for (int k = 0; k < Math.min(r.urns(), urns.length); k++) put(urns[k][0], 3, urns[k][1], Mat.RUIN_URN);
        int[][] spots = {{-2, 3, 13}, {3, 6, 22}, {2, 3, 12}, {-2, 6, 22}};
        for (int k = 0; k < Math.min(r.shulkers(), spots.length); k++) put(spots[k][0], spots[k][1], spots[k][2], Mat.SHULKER);
    }

    /** What the crew did: propped it up on its low side, threw out the stone it carried, and one of the Stilled sometimes goes on mending it. */
    private void ashore() {
        for (int z = 8; z <= 14; z += 3) {
            int f = along(5, z), a = -5; // a post up against its lowest course but one, and a foot to it
            for (int h = 1; h <= up(-4, 6, z); h++) if (onLand(a, 0, f) != null && onLand(a, h, f) == null) land(a, h, f, Mat.PURPUR_PILLAR);
            if (onLand(a - 1, 0, f) != null && onLand(a - 1, 1, f) == null) land(a - 1, 1, f, Mat.END_STONE_BRICKS);
        }
        Mat[][] thrown = {{Mat.PURPUR_PILLAR, Mat.PURPUR_PILLAR}, {beam(false)}, {Mat.END_STONE_BRICKS, Mat.END_STONE_BRICKS}, {Mat.PURPUR}, {Mat.CHISELED_BRICKS}, {Mat.END_STONE_BRICKS}, {Mat.PURPUR, Mat.PURPUR_SLAB}};
        for (Mat[] stack : thrown) {
            int[] to = free(7, -4, -2);
            for (int k = 0; to != null && k < stack.length; k++) land(to[0], to[1] + k, to[2], stack[k]);
        }
        int[] by = r.resident() ? free(6, -2, 5) : null;
        if (by != null) land(by[0], by[1], by[2], Mat.MENDER);
    }

    /** The free ground outside the hole nearest to (a, f) and no nearer the bow than {@code before}, off the way in; {a, h, f}, null for none. */
    private int[] free(int a0, int f0, int before) {
        int[] best = null;
        double least = Double.MAX_VALUE;
        for (int a = 5; a <= 11; a++)
            for (int f = -8; f <= before; f++) {
                double far = Math.hypot(a - a0, f - f0) + 0.01 * a;
                if (far >= least || Math.hypot(a - doorA(), f - doorF()) < 2.2) continue;
                for (int h = 1; h >= 0; h--)
                    if (ground(onLand(a, h - 1, f)) && onLand(a, h, f) == null && onLand(a, h + 1, f) == null && onLand(a, h + 2, f) == null) {
                        best = new int[] {a, h, f};
                        least = far;
                        break;
                    }
            }
        return best;
    }

    private static boolean ground(Mat m) {
        return m == Mat.END_STONE || m == Mat.BREATH_MOSS || m == Mat.END_COBBLE || m == Mat.VOID_SLATE;
    }
}
