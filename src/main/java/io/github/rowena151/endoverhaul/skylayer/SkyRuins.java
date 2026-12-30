package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The ruins adrift in the Starward Shoals (docs/22): now and then one floats a few stepping stones off the largest islet
 * of a chain. Pure maths like the rest of the sky: a whole ruin is worked out once ({@link SkyVolume}), kept a while, and
 * each chunk takes its own share of it.
 */
public final class SkyRuins {
    private SkyRuins() {}

    public enum Kind {
        /** The stump of an End City tower that a dragon tore loose with the ground it stood on: raked and burned, a bridge still sticking out of it, its lamp-keeper sometimes still at its lamp. */
        TORN_TOWER(17, 26),
        /** Where the First moored a stone below the way up, so that ships could find it. The land it was chained to went down; the chain came up with a piece of it, a well's rim and all. */
        SLIPPED_MOORING(13, 9),
        /** An End Ship that steered by a mooring's lamp once the stone had slipped, and ran up on an islet with its side torn open ({@link SkyShipwreck}). */
        STRANDED_SHIP(17, 26);

        /** How far it reaches from its middle, and how high over its ground. */
        final int reach, tall;

        Kind(int reach, int tall) {
            this.reach = reach;
            this.tall = tall;
        }
    }

    /** What the layout is told of ruins (config {@code skyLayer.ruins}). */
    public record Params(double chance, double tornTower, double slippedMooring, int shulkers, int urns, double wick, double turret, double vault, Ship ship) {
        public static final Params DEFAULT = new Params(0.105, 1, 1, 2, 2, 0.5, 0.65, 0.4, Ship.DEFAULT);
    }

    /** What the layout is told of the Stranded Ship: its weight beside the others, its Shulkers and Urns, and the chance somebody still mends it. */
    public record Ship(double weight, int shulkers, int urns, double mender) {
        public static final Ship DEFAULT = new Ship(1, 2, 2, 0.5);
    }

    /** One ruin: its middle, the y of its ground, the way (radians) and distance to the islet it lies off, the way to the nearest fixed star, and what is in it; {@code resident}: whether one of the First is still there, a tower's Wick or a ship's Stilled; {@code vault}: whether its Cracked Vault is still there (else an urn stands in its place). */
    public record Ruin(Kind kind, int x, int z, int ground, double toward, int off, double star, int links, int shulkers, int urns, boolean resident, boolean turret, boolean vault, long seed) {
        /** Where the way in stands, {x, y, z}: the ground on the side of its islet. */
        public int[] door() {
            int d = kind == Kind.SLIPPED_MOORING ? 9 : 7; // out past the mooring's leaning post
            return new int[] {x + (int) Math.round(Math.cos(toward) * d), ground, z + (int) Math.round(Math.sin(toward) * d)};
        }
    }

    // ---- where ----

    /** A mooring's chain hangs no lower than this over the sky biomes' foot, clear of the storm sea's highest swell. */
    private static final int CHAIN_CLEAR = 9, LINK_PITCH = 8;
    /** Inside a domain a ruin's top stays this far under the Wyrm Cradle's rocks. */
    private static final int CRADLE_CLEAR = 8;
    /** The room a Torn Tower needs that has no turret beside it. */
    static final int ALONE = 13;
    private static final Ruin NONE = new Ruin(Kind.TORN_TOWER, 0, 0, 0, 0, 0, 0, 0, 0, 0, false, false, false, 0);
    private static final ConcurrentHashMap<Long, Ruin> SITES = new ConcurrentHashMap<>();

    /** The ruin of Starward Shoals cell (i, j), or null. */
    public static Ruin ruin(ClusterLattice lattice, SkyLayout.Params p, int i, int j) {
        long key = SkyLayout.hash(lattice.seed(), i, j, 0x2B17 ^ p.hashCode());
        Ruin r = SITES.get(key);
        if (r == null) {
            if (SITES.size() > 16384) SITES.clear();
            r = site(lattice, p, i, j);
            if (r == null) r = NONE;
            SITES.putIfAbsent(key, r);
        }
        return r == NONE ? null : r;
    }

    private static Ruin site(ClusterLattice lattice, SkyLayout.Params p, int i, int j) {
        long h = SkyLayout.hash(lattice.seed(), i, j, 0x2B17);
        Params q = p.ruins();
        if (SkyLayout.unit(h) >= q.chance()) return null;
        SkyLayout.Rock by = null;
        for (SkyLayout.Rock r : SkyLayout.shoals(lattice, p, i, j)) if (by == null || r.radius() > by.radius()) by = r;
        if (by == null) return null;
        int links = Math.min(6, 1 + Math.floorDiv(by.top() - 8 - p.biomeBottom() - CHAIN_CLEAR, LINK_PITCH));
        double tower = q.tornTower(), mooring = links < 3 ? 0 : q.slippedMooring(), all = tower + mooring + q.ship().weight();
        if (all <= 0) return null;
        double pick = SkyLayout.unit(SkyLayout.mix(h + 1)) * all;
        Kind kind = pick < tower ? Kind.TORN_TOWER : pick < tower + mooring ? Kind.SLIPPED_MOORING : Kind.STRANDED_SHIP;
        boolean ship = kind == Kind.STRANDED_SHIP;
        List<SkyLayout.Rock> others = new ArrayList<>();
        for (int a = i - 1; a <= i + 1; a++) for (int b = j - 1; b <= j + 1; b++) others.addAll(SkyLayout.shoals(lattice, p, a, b));
        others.remove(by);
        int cell = p.shoalCell();
        double first = SkyLayout.unit(SkyLayout.mix(h + 2)) * Math.PI * 2;
        boolean turret = kind == Kind.TORN_TOWER && SkyLayout.unit(SkyLayout.mix(h + 5)) < q.turret();
        int reach = kind == Kind.TORN_TOWER && !turret ? ALONE : kind.reach;
        next:
        for (int k = 0; k < 48; k++) {
            double a = first + k * Math.PI / 24;
            // off a flank, where the rim lies about level with the islet's middle: the stepping stones come in a step over it
            double rim = SkyShapes.reach(by, a);
            int off = (int) Math.ceil(rim) + 13, edge = SkyShapes.isletTop(by, by.x() + (int) Math.round(Math.cos(a) * (rim - 1)), by.z() + (int) Math.round(Math.sin(a) * (rim - 1)));
            if (Math.abs(edge - by.top()) > 3) continue;
            int x = by.x() + (int) Math.round(Math.cos(a) * off), z = by.z() + (int) Math.round(Math.sin(a) * off);
            // inside its own cell, so no two ruins ever meet
            if (x - reach < i * cell || x + reach >= (i + 1) * cell || z - reach < j * cell || z + reach >= (j + 1) * cell) continue;
            if (SkyLayout.nearRoost(lattice, p, x, z, 24) || SkyLayout.haloAt(lattice, p, x, z, 24) != null || SkyMoult.at(lattice, p, x, z, reach + 4) != null || SkyGreat.at(lattice, p, x, z, reach + 4) != null) continue;
            if (edge + 1 + kind.tall >= p.cradleBottom() - CRADLE_CLEAR && SkyLayout.inDomain(lattice, x, z)) continue;
            for (SkyLayout.Rock o : others) if (Math.hypot(o.x() - x, o.z() - z) < reach + SkyShapes.farthest(o) + 2) continue next;
            return new Ruin(kind, x, z, edge + 1, Math.atan2(by.z() - z, by.x() - x), off, SkyLayout.starward(lattice, p, x, z), links, ship ? q.ship().shulkers() : q.shulkers(), ship ? q.ship().urns() : q.urns(), SkyLayout.unit(SkyLayout.mix(h + 4)) < (ship ? q.ship().mender() : q.wick()), turret, SkyLayout.unit(SkyLayout.mix(h + 6)) < q.vault(), SkyLayout.mix(h + 3));
        }
        return null;
    }

    // ---- what ----

    /** A ruin as the feature draws it, a chunk at a time. */
    public record RuinShape(Ruin r) implements SkyShapes.Shape {
        @Override
        public void fill(int x0, int z0, SkyShapes.Sink sink) {
            built(r).fill(x0, z0, sink);
        }
    }

    /** The volume's half width: a ruin with its stepping stones. */
    static final int R = 18;
    private static final ConcurrentHashMap<Ruin, SkyVolume.Packed> BUILT = new ConcurrentHashMap<>();

    private static SkyVolume.Packed built(Ruin r) {
        SkyVolume.Packed b = BUILT.get(r);
        if (b != null) return b;
        if (BUILT.size() > 24) BUILT.clear();
        b = new Work(r).build();
        BUILT.putIfAbsent(r, b);
        return b;
    }

    /** The nearest of the four ways to a ruin's islet, {x, z}. */
    static int[] way(Ruin r) {
        double x = Math.cos(r.toward()), z = Math.sin(r.toward());
        return Math.abs(x) >= Math.abs(z) ? new int[] {(int) Math.signum(x), 0} : new int[] {0, (int) Math.signum(z)};
    }

    /** One ruin under construction, in its own axes: {@code a} toward the islet it lies off (the nearest of the four ways), {@code c} across, {@code h} over its ground. */
    private static final class Work {
        private final Ruin r;
        private final long s;
        private final int ax, az;
        private final SkyVolume v = new SkyVolume(R, -64, 32);

        Work(Ruin r) {
            this.r = r;
            s = r.seed();
            int[] w = way(r);
            ax = w[0];
            az = w[1];
        }

        SkyVolume.Packed build() {
            if (r.kind() == Kind.TORN_TOWER) tornTower();
            else if (r.kind() == Kind.SLIPPED_MOORING) slippedMooring();
            else new SkyShipwreck(r, v, ax, az).lay();
            stones();
            return v.pack(r.x(), r.z(), r.ground());
        }

        private void put(int a, int h, int c, Mat m) {
            v.set(a * ax - c * az, h, a * az + c * ax, m);
        }

        private Mat look(int a, int h, int c) {
            return v.get(a * ax - c * az, h, a * az + c * ax);
        }

        private double n(int k, double x, double z) {
            return SkyShapes.noise(s + k * 7919L, x, z);
        }

        private double u(int k) {
            return SkyLayout.unit(SkyLayout.mix(s + 1000 + k));
        }

        /** The ground it floats on: a torn round of End Stone about {@code size} across its middle, {@code depth} deep, one course of slate through it. */
        private void ground(double size, double depth) {
            int q = (int) (size * 1.2) + 1;
            for (int x = -q; x <= q; x++)
                for (int z = -q; z <= q; z++) {
                    double b = Math.atan2(z, x), t = Math.hypot(x, z) / (size * (0.86 + 0.34 * n(1, 3 + 2.2 * Math.cos(b), 3 + 2.2 * Math.sin(b))));
                    if (t > 1) continue;
                    int top = t > 0.86 ? -1 : 0;
                    int low = top - 1 - (int) Math.round(depth * Math.pow(1 - t, 1.1) * (0.55 + 0.8 * n(3, x / 2.8 + 40, z / 2.8 + 40)));
                    for (int h = low; h <= top; h++) v.set(x, h, z, h == -4 || h < -8 ? Mat.VOID_SLATE : Mat.END_STONE); // one course, and the tips
                    if (t > 0.45 && t < 0.86 && n(4, x / 3.5 + 40, z / 3.5 + 40) > 0.72) v.set(x, top, z, Mat.BREATH_MOSS);
                }
        }

        /** Stepping stones over the gap to the islet, a stride apart. */
        private void stones() {
            double x = Math.cos(r.toward()), z = Math.sin(r.toward());
            for (int d = 9; d <= 15; d += 3) {
                int cx = (int) Math.round(x * d), cz = (int) Math.round(z * d), h = d == 15 ? -1 : 0; // the last level with the islet's rim, a step down
                for (int i = -1; i <= 1; i++)
                    for (int j = -1; j <= 1; j++) {
                        if (Math.abs(i) + Math.abs(j) == 2 && SkyLayout.unit(SkyLayout.hash(s + d, i, j, 5)) < 0.6 || v.get(cx + i, h, cz + j) != null) continue;
                        v.set(cx + i, h, cz + j, Mat.END_STONE);
                        if (i == 0 && j == 0) v.set(cx, h - 1, cz, Mat.VOID_SLATE);
                    }
            }
        }

        // ---- the Torn Tower ----

        /** Height of a storey, floor to floor; each has slid one block off the one under it. */
        private static final int STOREY = 7;

        private Mat purpur(int a, int h, int c) {
            return n(10, (a + c) / 2.6 + 50, h / 2.6 + 50) > 0.66 ? Mat.CRUMBLED_PURPUR : Mat.PURPUR;
        }

        /** How much of the tower is torn off at (a, c), 0 none to over 1 all: worst at the back corner and up high. */
        private boolean torn(int a, int h, int c, int side) {
            double away = (-a * 0.8 + c * side * 0.7) / 5; // -1.5 the corner by the door .. 1.5 the torn one
            double rough = n(11, (a + 60) / 2.2 + h * 0.31, (c + 60) / 2.2 - h * 0.27);
            return away * 0.75 + h / 21.0 + 0.75 * rough > 1.3;
        }

        private void tornTower() {
            ground(9, 11);
            int side = u(1) < 0.5 ? 1 : -1, slide = u(2) < 0.5 ? 1 : -1;
            for (int f = 0; f < 3; f++) {
                int o = f * slide, base = f * STOREY, out = f == 2 ? 5 : 4;
                for (int a = -out; a <= out; a++)
                    for (int c = -out; c <= out; c++) {
                        // the floor, its rim a course of End Stone Bricks; the top one juts out like a city's
                        int edge = Math.max(Math.abs(a), Math.abs(c));
                        if (f == 0 || !torn(a, base, c, side)) put(a, base, c + o, edge >= 4 ? brick(a, base, c) : purpur(a, base, c));
                        if (edge != out) continue;
                        int tall = f == 2 ? 3 + (int) (5 * n(12, a / 2.0 + 30, c / 2.0 + 30)) : STOREY - 1;
                        for (int h = base + 1; h <= base + tall; h++) {
                            if (torn(a, h, c, side)) continue;
                            int up = h - base, along = Math.abs(a) == out ? Math.abs(c) : Math.abs(a);
                            boolean corner = along == out, window = along <= 1 && up >= 3 && up <= 4;
                            put(a, h, c + o, corner ? Mat.PURPUR_PILLAR : window ? u(200 + f * 40 + a * 7 + c) < 0.5 ? Mat.MAGENTA_GLASS : null : purpur(a, h, c));
                        }
                    }
            }
            // the door, facing its islet
            for (int c = -1; c <= 1; c++) for (int h = 1; h <= 3; h++) put(4, h, c, h == 3 && c != 0 ? Mat.PURPUR : null);
            // stairs of slabs and blocks round the walls, from beside the door up through each floor
            List<int[]> ring = new ArrayList<>();
            for (int c = 2; c <= 3; c++) ring.add(new int[] {3, c});
            for (int a = 2; a >= -3; a--) ring.add(new int[] {a, 3});
            for (int c = 2; c >= -3; c--) ring.add(new int[] {-3, c});
            for (int a = -2; a <= 3; a++) ring.add(new int[] {a, -3});
            for (int c = -2; c <= 1; c++) ring.add(new int[] {3, c});
            for (int f = 0; f < 2; f++)
                for (int k = 0; k < 2 * STOREY; k++) {
                    int[] at = ring.get((k + f * (2 * STOREY + 2)) % ring.size());
                    int a = at[0], c = at[1] * -side + f * slide, h = f * STOREY + 1 + k / 2; // up the whole walls, away from the tear
                    for (int y = h + 1; y <= h + 3; y++) if (y - f * STOREY >= 5 || k == 0) put(a, y, c, null);
                    put(a, h, c, k % 2 == 0 ? Mat.PURPUR_SLAB : purpur(a, h, c));
                }
            // what is left of the upper floors still joins one stair to the next, and the last to the vault
            for (int a = -2; a <= 0; a++) for (int c = 2; c <= 3; c++) floor(a, STOREY, c * side + slide);
            for (int a = -1; a <= 4; a++) for (int c = 0; c <= (a < 3 ? 2 : 0); c++) floor(a, 2 * STOREY, -c * side + slide);
            raked(side, slide);
            bridge(side, slide);
            tornDressing(side, slide);
            use(side, slide);
            fallen(side, slide);
        }

        /** Floor at (a, h, c) if there is none. */
        private void floor(int a, int h, int c) {
            if (look(a, h, c) == null) put(a, h, c, purpur(a, h, c));
        }

        private Mat brick(int a, int h, int c) {
            return n(13, (a + c) / 2.4 + 50, h / 2.4 + 50) > 0.62 ? Mat.CRACKED_BRICKS : Mat.END_STONE_BRICKS;
        }

        /** What tore it loose: four claws drawn slantwise down through the wall by the tear, and the ground under it burned. */
        private void raked(int side, int slide) {
            for (int k = 0; k < 4; k++)
                for (int t = 0; t < 9 - k % 2 * 2; t++) {
                    int a = 3 - k * 2 - t / 3, h = 12 - t - k % 2, o = h / STOREY * slide;
                    if (Math.abs(a) > 3 || h % STOREY == 0) continue;
                    put(a, h, 4 * side + o, null);
                }
            for (int a = -8; a <= 3; a++)
                for (int c = -8; c <= 8; c++) {
                    Mat m = look(a, 0, c);
                    if ((m == Mat.END_STONE || m == Mat.BREATH_MOSS) && c * side - a > 5 && n(14, a / 2.4 + 50, c / 2.4 + 50) > 0.42) put(a, 0, c, Mat.SCORCHED);
                }
        }

        /** The stub of a bridge from its middle floor to the next tower of its city, wherever that is now. */
        private void bridge(int side, int slide) {
            int from = -4 * side + slide, out = 4 + (int) (u(80) * 2);
            for (int a = -1; a <= 1; a++) {
                for (int h = 1; h <= 3; h++) put(a, STOREY + h, from, null);
                int far = a == 0 ? 4 : out - (int) (u(81 + a) * 2.5);
                for (int t = 0; t <= far; t++) put(a, STOREY, from - t * side, a == 0 ? purpur(t, STOREY, 9) : brick(a, STOREY, from - t));
                for (int t = 1; a != 0 && t <= far - 1; t++) put(a, STOREY + 1, from - t * side, t % 3 == 1 ? Mat.BRICK_POST : t == far - 1 ? null : Mat.PURPUR_SLAB);
            }
            put(0, STOREY + 4, from, Mat.END_STONE_BRICKS);
            if (r.turret()) turret(from - 9 * side, side);
        }

        /**
         * What the bridge led to, or what came away with it: the foot of the next tower, two steps of air past the bridge's
         * end. Its floor is about {@code mid}, five by five on a root of torn stone; some of its wall stands, a light, and one urn.
         */
        private void turret(int mid, int side) {
            for (int a = -2; a <= 2; a++)
                for (int k = -2; k <= 2; k++) { // k: from the bridge's side out
                    int c = mid - k * side, edge = Math.max(Math.abs(a), Math.abs(k));
                    boolean corner = Math.abs(a) == 2 && Math.abs(k) == 2;
                    put(a, STOREY, c, edge == 2 ? brick(a, STOREY, c) : purpur(a, STOREY, c));
                    int root = corner ? 1 : 2 + (int) ((3 - edge) * (1 + 1.4 * n(15, a / 1.6 + 40, k / 1.6 + 40)));
                    for (int h = 1; h <= root; h++) put(a, STOREY - h, c, h == 1 ? brick(a, STOREY - h, c) : h < 4 ? Mat.CRUMBLED_PURPUR : Mat.END_STONE_BRICKS);
                    if (edge < 2 || k == -2 && Math.abs(a) < 2) continue; // open toward the bridge
                    int tall = corner ? k > 0 ? 5 : 3 : k == 2 ? 3 - Math.abs(a - 1) : (int) (u(500 + a * 7 + k) * 3);
                    for (int h = 1; h <= tall; h++) put(a, STOREY + h, c, corner ? Mat.PURPUR_PILLAR : purpur(a, STOREY + h, c));
                    if (corner && k > 0 && a > 0) put(a, STOREY + tall + 1, c, Mat.END_ROD);
                }
            put(-1, STOREY + 1, mid - side, Mat.RUIN_URN);
        }

        /** Its ground floor: what came down inside when the corner went, heaped under the tear, and the lights still burning at the top's corners. */
        private void fallen(int side, int slide) {
            for (int a = -2; a <= 2; a++)
                for (int c = 0; c <= 3; c++) {
                    int high = (int) Math.round(2.6 - 0.8 * (a + 2) - 0.75 * (3 - c) + 1.1 * n(16, a / 1.5 + 40, c / 1.5 + 40));
                    for (int h = 1; h <= Math.min(high, 2); h++)
                        if (look(a, h, c * side) == null) put(a, h, c * side, u(520 + a * 9 + c * 3 + h) < 0.3 ? Mat.END_STONE_BRICKS : u(560 + a * 9 + c * 3 + h) < 0.45 ? Mat.PURPUR : Mat.CRUMBLED_PURPUR);
                }
            for (int a = -5; a <= 5; a += 10)
                for (int c = -5; c <= 5; c += 10) {
                    int h = 2 * STOREY + 9;
                    while (h > 2 * STOREY && look(a, h, c + 2 * slide) == null) h--;
                    if (h > 2 * STOREY + 1) put(a, h + 1, c + 2 * slide, Mat.END_ROD);
                }
        }

        /** What the First used it for, still to be read off its middle floor, and who is left up at its lamp. */
        private void use(int side, int slide) {
            int f = STOREY, w = (int) (u(90) * 3);
            if (w == 0) { // the masons': cut pillars stacked by the wall, rubble, one block they had begun to carve
                stand(2, f, -2 * side + slide, Mat.PURPUR_PILLAR, 2);
                stand(1, f, -2 * side + slide, Mat.PURPUR_PILLAR, 1);
                stand(2, f, side + slide, Mat.CHISELED_BRICKS, 1);
                stand(0, f, side + slide, Mat.END_COBBLE, 1);
            } else if (w == 1) { // the loft: a frame with skins hung on it to dry for wings
                int c = slide - side;
                stand(0, f, c, Mat.BRICK_POST, 3);
                stand(2, f, c, Mat.BRICK_POST, 3);
                for (int a = 0; a <= 2; a++) put(a, f + 4, c, Mat.END_STONE_BRICKS);
                put(1, f + 3, c, Mat.TATTERS);
                put(1, f + 2, c, Mat.TATTERS_TIP);
            } else { // the lamp room: lights for ships, trimmed here
                stand(2, f, -2 * side + slide, Mat.END_STONE_BRICKS, 1);
                put(2, f + 2, -2 * side + slide, Mat.END_ROD);
                stand(2, f, side + slide, Mat.SHELF_CRYSTAL, 1);
                stand(0, f, -2 * side + slide, Mat.MAGENTA_GLASS, 1);
            }
            int c = 2 * slide - side;
            if (r.resident() && look(2, 2 * STOREY, c) != null) {
                for (int h = 1; h <= 3; h++) put(2, 2 * STOREY + h, c, null);
                put(2, 2 * STOREY + 1, c, Mat.WICK);
            }
        }

        /** {@code tall} blocks on the floor at height {@code h}, if there is floor left there and nothing on it. */
        private void stand(int a, int h, int c, Mat m, int tall) {
            if (look(a, h, c) == null || look(a, h + 1, c) != null) return;
            for (int y = 1; y <= tall; y++) put(a, h + y, c, m);
        }

        private void tornDressing(int side, int slide) {
            // the tower's own vault, its lock broken by the fall, stands on the highest floor against what wall is left, by the door's side
            int top = 2 * STOREY, o = 2 * slide;
            Mat face = ax > 0 ? Mat.CITY_VAULT_WEST : ax < 0 ? Mat.CITY_VAULT_EAST : az > 0 ? Mat.CITY_VAULT_NORTH : Mat.CITY_VAULT_SOUTH;
            for (int h = 0; h <= 3; h++) for (int c = -1; c <= 1; c++) put(5, top + h, c + o, h == 0 ? brick(5, top, c) : purpur(5, top + h, c));
            for (int c = -1; c <= 1; c++) floor(4, top, c + o);
            put(4, top + 1, o, r.vault() ? face : Mat.RUIN_URN);
            put(4, top + 2, o, null);
            int[][] spots = {{2, STOREY, 0}, {0, top, -2 * side}, {0, 0, 0}, {-1, STOREY, -2 * side}};
            for (int k = 0; k < Math.min(r.shulkers(), spots.length); k++) {
                int[] q = spots[k];
                int c = q[2] + q[1] / STOREY * slide;
                if (look(q[0], q[1], c) == null) put(q[0], q[1], c, purpur(q[0], q[1], q[2]));
                put(q[0], q[1] + 1, c, Mat.SHULKER);
            }
            // what broke off drifts beside the tear, as whole lumps of wall
            for (int k = 0; k < 7; k++) {
                double b = Math.atan2(0.7 * side, -0.8) + (u(40 + k) - 0.5) * 1.7, d = 8 + u(50 + k) * 4;
                int a = (int) Math.round(Math.cos(b) * d), c = (int) Math.round(Math.sin(b) * d), h = 6 + (int) (u(60 + k) * 15);
                int wide = u(70 + k) < 0.5 ? 1 : 0;
                for (int i = -wide; i <= 1; i++) for (int j = 0; j <= 1; j++) for (int y = 0; y <= 1 + wide; y++)
                    if (SkyLayout.unit(SkyLayout.hash(s + k, i * 3 + j, y, 9)) < 0.72 && look(a + i, h + y, c + j) == null) put(a + i, h + y, c + j, y == 0 && k % 3 == 0 ? brick(a, h, c) : purpur(a + i, h + y, c + j));
            }
        }

        // ---- the Slipped Mooring ----

        private void slippedMooring() {
            ground(11, 9);
            stage();
            // the shaft the chain runs through, its lip a course of brick
            for (int x = -7; x <= 7; x++)
                for (int z = -7; z <= 7; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= 5.3) for (int h = -24; h <= 3; h++) v.set(x, h, z, null);
                    else if (d <= 6.4) v.set(x, 0, z, brick(x, 0, z));
                }
            // the pin it hangs from, on two blocks of masonry
            for (int side = -1; side <= 1; side += 2)
                for (int c = 6; c <= 8; c++) for (int a = -1; a <= 1; a++) for (int h = 0; h <= (c == 8 ? 2 : 1); h++) put(a, h, side * c, brick(a, h, c));
            for (int c = -7; c <= 7; c++) for (int h = 2; h <= 3; h++) put(0, h, c, Math.abs(c) > 5 ? Mat.END_STONE_BRICKS : brick(0, h, c));
            int last = -(r.links() - 1) * LINK_PITCH;
            // the piece it was tied to, still in its last link
            int held = last - 5;
            for (int x = -6; x <= 6; x++)
                for (int z = -6; z <= 6; z++) {
                    double t = Math.hypot(x, z) / (5 + 1.2 * n(20, x / 2.5 + 30, z / 2.5 + 30));
                    if (t > 1) continue;
                    int low = held - (int) Math.round(4 * Math.sqrt(1 - t) + 1.5 * n(21, x / 2.0 + 30, z / 2.0 + 30));
                    for (int h = low; h <= held; h++) v.set(x, h, z, h == held - 2 ? Mat.VOID_SLATE : Mat.END_STONE);
                }
            well(held);
            for (int k = 0; k < r.links(); k++) link(-k * LINK_PITCH, k % 2 == 0);
            // the First's urns lie there, and what a dragon's hoard left in the stone
            int[][] urns = {{3, -3}, {-3, 3}, {-3, -3}, {-2, 2}};
            for (int k = 0; k < Math.min(r.urns(), urns.length); k++) {
                put(urns[k][0], held, urns[k][1], Mat.END_STONE);
                put(urns[k][0], held + 1, urns[k][1], Mat.RUIN_URN);
            }
            for (int[] q : new int[][] {{1, 2, 0}, {2, 3, 0}, {-2, -1, -1}}) put(q[0], held + q[2], q[1], Mat.HOARD);
            // a Driftvine down the shaft from a leaning post: the way down, and back up
            for (int h = 0; h <= 3; h++) put(5, h, 4, brick(5, h, 4));
            put(4, 0, 5, brick(4, 0, 5));
            put(4, 0, 3, brick(4, 0, 3)); // a ledge square to the vine: climbing out by a corner alone, one slides off beside it
            put(4, 3, 4, Mat.END_STONE_BRICKS);
            put(4, 3, 3, Mat.END_STONE_BRICKS);
            put(3, 3, 3, Mat.END_STONE_BRICKS);
            put(3, held, 3, Mat.END_STONE);
            for (int h = 2; h > held; h--) put(3, h, 3, h == held + 1 ? Mat.VINE_TIP : u(300 - h) < 0.12 ? Mat.VINE_RIPE : Mat.VINE);
        }

        /** The well the chain was made fast in, broken: some of its rim, its bed dry, and sculk where the ones who kept it stayed. */
        private void well(int held) {
            double gap = u(95) * Math.PI * 2;
            for (int a = -5; a <= 5; a++)
                for (int c = -5; c <= 5; c++) {
                    double d = Math.hypot(a, c), b = Math.atan2(c, a);
                    if (look(a, held, c) == null || d > 4.6) continue;
                    if (d < 3.6) put(a, held, c, n(22, a / 2.0 + 30, c / 2.0 + 30) > 0.5 ? Mat.SCULK : Mat.VOID_SLATE);
                    else {
                        put(a, held, c, brick(a, held, c));
                        if (Math.abs(Math.IEEEremainder(b - gap, Math.PI * 2)) > 1.1 && !(a > 1 && c > 1) && u(400 + a * 11 + c) < 0.85) put(a, held + 1, c, brick(a, held + 1, c));
                    }
                }
        }

        /** The landing stage, out toward the fixed star the ships came up by: posts to tie up to, and the lamp at its end. */
        private void stage() {
            double b = r.star(), off = Math.IEEEremainder(b - r.toward(), Math.PI * 2);
            if (Math.abs(off) < 0.75) b = r.toward() + (off < 0 ? -0.75 : 0.75); // beside the stepping stones, not on them
            double x = Math.cos(b), z = Math.sin(b);
            for (double d = 8.8; d <= 13; d += 0.4)
                for (double w = -1.4; w <= 1.4; w += 0.4) {
                    int i = (int) Math.round(x * d - z * w), j = (int) Math.round(z * d + x * w);
                    v.set(i, 0, j, Math.abs(w) < 0.7 ? Mat.PURPUR : brick(i, 0, j));
                    if (d < 11.4 && v.get(i, -1, j) == null) v.set(i, -1, j, Mat.VOID_SLATE);
                }
            for (int k = 0; k < 4; k++) {
                double d = k < 2 ? 10 : 12.6, w = k % 2 == 0 ? -1.3 : 1.3;
                int i = (int) Math.round(x * d - z * w), j = (int) Math.round(z * d + x * w);
                v.set(i, 0, j, Mat.END_STONE_BRICKS);
                v.set(i, 1, j, Mat.BRICK_POST);
                if (k != 3) continue;
                v.set(i, 2, j, Mat.BRICK_POST);
                v.set(i, 3, j, Mat.END_ROD);
            }
        }

        /** One link of the great chain, its middle at height {@code mid}: a long ring lying in the plane across the pin, or along it. */
        private void link(int mid, boolean across) {
            for (double t = 0; t < 1; t += 0.004) {
                // round a stadium: two straight sides of 4, two half rounds of radius 3
                double p = t * (8 + 6 * Math.PI), w, h;
                if (p < 4) {
                    w = 3;
                    h = p - 2;
                } else if (p < 4 + 3 * Math.PI) {
                    double b = (p - 4) / 3;
                    w = 3 * Math.cos(b);
                    h = 2 + 3 * Math.sin(b);
                } else if (p < 8 + 3 * Math.PI) {
                    w = -3;
                    h = 2 - (p - 4 - 3 * Math.PI);
                } else {
                    double b = Math.PI + (p - 8 - 3 * Math.PI) / 3;
                    w = 3 * Math.cos(b);
                    h = -2 + 3 * Math.sin(b);
                }
                int cw = (int) Math.round(w), ch = mid + (int) Math.round(h);
                int out = w > 0.5 ? 1 : w < -0.5 ? -1 : 0, up = h > 2.5 ? 1 : h < -2.5 ? -1 : 0;
                for (int i = 0; i <= 1; i++) // two thick, laid outward so the ring stays open, and two broad
                    for (int k = 0; k <= 1; k++) {
                        int q = cw + (Math.abs(w) > 2 ? i * out : 0), y = ch + (Math.abs(w) > 2 ? 0 : i * up);
                        put(across ? q : k, y, across ? k : q, brick(q, y, mid));
                    }
            }
        }
    }
}
