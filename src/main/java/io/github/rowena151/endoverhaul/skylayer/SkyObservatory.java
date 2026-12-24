package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Starward Observatory (docs/22, docs/23): the Halo's dungeon. The First who built the cities made it once the dragons' sky
 * had come down, to count what came through and to find a way out past it. They fixed one star so that something up there
 * would hold still to be measured by; it held them still too. A stepped bowl hangs under a
 * Halo's Fixed Star inside its rings, with a Trial Core on the star map in its middle and a Trial Vault under the great
 * glass that points at the star; the broken bands of an armillary sphere stand round the star itself. A stair winds down
 * to it from the Halo's spoke. Pure maths like the rest of the sky: worked out whole once ({@link SkyVolume}), kept a while,
 * and each chunk takes its own share.
 */
public final class SkyObservatory {
    private SkyObservatory() {}

    /** What the layout is told of Observatories (config {@code skyLayer.observatory}). */
    public record Params(double chance, int urns, int relief, int minCells, int maxCells, double watcher) {
        public static final Params DEFAULT = new Params(1.0, 3, 3, 2, 3, 0.8);
    }

    /** One Observatory: the Halo's middle and platform height, its spoke's bearing, how high the spoke is where the stair leaves it, which way round the stair goes, how many side rooms are cut into the bowl, and whether a watcher still stands in theirs. */
    public record Observatory(int x, int y, int z, double spoke, int from, int turn, int urns, int relief, int cells, boolean watcher, long seed) {
        /** The Trial Core's block, {x, y, z}. */
        public int[] core() {
            return new int[] {x, y + FLOOR + 1, z};
        }

        /** The Trial Vault's block, {x, y, z}. */
        public int[] vault() {
            double b = glass();
            return new int[] {x + (int) Math.round(Math.cos(b) * VAULT), y + FLOOR + 1, z + (int) Math.round(Math.sin(b) * VAULT)};
        }

        /** Where the stair leaves the spoke, {x, y, z} (the ground). */
        public int[] door() {
            return new int[] {x + (int) Math.round(Math.cos(spoke) * STAIR), y + from, z + (int) Math.round(Math.sin(spoke) * STAIR)};
        }

        /** Radians the stair goes round for each block down, and in all. */
        private double sweep() {
            return (from - RIM) * PACE;
        }

        /** The bearing of side room {@code k}: the chart room faces the bowl's broken side, the watchers' stands next to it, the fallen star lies near the foot of the stair. */
        public double cell(int k) {
            double sway = 0.24 * (SkyLayout.unit(SkyLayout.mix(seed + 60 + k)) - 0.5);
            return glass() + turn * (k == 0 ? -1.46 + sway * 0.4 : k == 1 ? -2.42 : Math.PI - 0.24 + sway * 0.5);
        }

        /** The bearing of the great glass and the vault under it: across from where the stair comes in. */
        double glass() {
            return spoke + turn * sweep() + Math.PI;
        }
    }

    /** Heights over the Halo's platform: the arena's floor and the bowl's rim. */
    private static final int FLOOR = -19, RIM = -12;
    /** Distances from the middle: the floor's edge, the last tier's, the rim's, the stair's middle, the vault, the sighting stones. */
    private static final double INNER = 11, TIERS = 17, OUTER = 19.3, STAIR = 18.5, VAULT = 10, SIGHT = 6;
    /** The stair's turn for each block down: a stride and a half. */
    private static final double PACE = 1.5 / STAIR;
    /** The star over the platform; the volume's half width, lowest and highest. */
    private static final int STAR = SkyShapes.STAR_RISE, LOW = -40, HIGH = 26;
    static final int R = 22;
    /** The course of slate that runs through the bowl's underside. */
    private static final int JOINT = FLOOR - 4;
    /** How much deeper than the outermost each ring of the underside lies, inward. */
    private static final int[] DEEPER = {0, 2, 3, 4, 5, 6};

    /** The Observatory of Halo {@code h}, or null. */
    public static Observatory at(Params p, SkyLayout.Halo h) {
        long s = SkyLayout.mix(h.seed() + 0x0B5E);
        if (SkyLayout.unit(s) >= p.chance()) return null;
        double spoke = SkyShapes.spoke(h);
        int from = (int) Math.round(SkyShapes.tilt(h, 0, spoke) * STAIR / SkyShapes.innerRing(h));
        return new Observatory(h.x(), h.y(), h.z(), spoke, from, SkyLayout.unit(SkyLayout.mix(s + 1)) < 0.5 ? 1 : -1, p.urns(), p.relief(),
                p.minCells() + (int) (SkyLayout.unit(SkyLayout.mix(s + 3)) * (Math.max(p.minCells(), p.maxCells()) - p.minCells() + 1)), SkyLayout.unit(SkyLayout.mix(s + 4)) < p.watcher(), SkyLayout.mix(s + 2));
    }

    /** An Observatory as the feature draws it, a chunk at a time. */
    public record ObservatoryShape(Observatory o) implements SkyShapes.Shape {
        @Override
        public void fill(int x0, int z0, SkyShapes.Sink sink) {
            built(o).fill(x0, z0, sink);
        }
    }

    private static final ConcurrentHashMap<Observatory, SkyVolume.Packed> BUILT = new ConcurrentHashMap<>();

    private static SkyVolume.Packed built(Observatory o) {
        SkyVolume.Packed b = BUILT.get(o);
        if (b != null) return b;
        if (BUILT.size() > 16) BUILT.clear();
        b = new Work(o).build();
        BUILT.putIfAbsent(o, b);
        return b;
    }

    /** One Observatory under construction. Places are given by bearing {@code b}, distance {@code d} and height {@code h} from the platform's middle. */
    private static final class Work {
        private final Observatory o;
        private final long s;
        private final SkyVolume v = new SkyVolume(R, LOW, HIGH);
        /** Where the bowl's side has broken away. */
        private final double broken;

        Work(Observatory o) {
            this.o = o;
            s = o.seed();
            broken = o.glass() + o.turn() * 1.25;
        }

        SkyVolume.Packed build() {
            bowl();
            plumb();
            map();
            pillars();
            stair();
            greatGlass();
            for (int k = 0; k < o.cells(); k++) cell(k);
            things();
            sights();
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) v.set(x, FLOOR, z, Mat.CRACKED_BRICKS);
            v.set(0, FLOOR, 0, Mat.END_STONE_BRICKS);
            v.set(0, FLOOR + 1, 0, Mat.OBSERVATORY_CORE);
            spheres();
            v.relief(FLOOR, INNER, o.relief(), Mat.END_STONE_BRICKS, floor());
            return v.pack(o.x(), o.z(), o.y());
        }

        /** The lie of the star map's floor: one of three. */
        private SkyVolume.Lie floor() {
            double c = Math.cos(o.glass()), sn = Math.sin(o.glass()), start = 2.6 + u(171);
            return switch ((int) (u(170) * 3)) {
                // a dial: each hour a step higher, up from the glass on both sides and down again across from it
                case 0 -> (x, z) -> 3 - Math.abs(3 - Math.round(off(Math.atan2(z, x), o.glass()) / (Math.PI / 6)));
                // orbits: rings of raised and sunken floor round the core
                case 1 -> (x, z) -> 3.4 * Math.sin((Math.hypot(x, z) - start) * Math.PI / 5.2);
                // benches: it climbs toward the glass, a broad step at a time, as if to look up through it
                default -> (x, z) -> (x * c + z * sn) * 0.36;
            };
        }

        /**
         * A side room behind an arch in the bowl's tiers. The first is the chart room: the stars set in one wall, and in the other
         * a column of obsidian for every watch, as tall as the dragons it counted. In the second the watchers stood between
         * watches. In the third lies a star that fell, Hoard Crystal in its rock, and the wall it came through stands open.
         */
        private void cell(int k) {
            double b = o.cell(k), c = Math.cos(b), sn = Math.sin(b);
            if (k == 1) {
                watchers(b);
                return;
            }
            boolean fallen = k == 2;
            for (int x = -R; x <= R; x++)
                for (int z = -R; z <= R; z++) {
                    double d = x * c + z * sn, w = Math.abs(-x * sn + z * c);
                    if (d < 10.5 || d > 21.4 || w > 4.5) continue;
                    boolean in = d > 14.4 && d < 20.4 && w < 3.5, way = d <= 14.4 && w < 1.5;
                    if (!in && !way && d < 13.4) continue;
                    boolean hole = fallen && d >= 20.4 && w < 2.2 + n(9, x / 2.0, z / 2.0);
                    // its underside steps in like the bowl's
                    for (int h = FLOOR - 3 - (d < 13.4 ? 0 : (int) Math.min(3, Math.min(4.5 - w, 21.4 - d))); h <= FLOOR + 6; h++) {
                        boolean room = h > FLOOR && (in || way) && h <= FLOOR + 4 || hole && h > FLOOR && h <= FLOOR + 3;
                        if (room) v.set(x, h, z, null);
                        else if (h == FLOOR && (in || way)) v.set(x, h, z, w < 0.6 ? Mat.VOID_SLATE : brick(x, h, z));
                        else if (d >= 13.4 && v.get(x, h, z) == null && (h < FLOOR + 6 || d < 14.4 && w < 2.5)) v.set(x, h, z, h < FLOOR - 1 ? Mat.END_STONE : h == FLOOR + 5 || h > FLOOR + 2 && d < 14.4 ? Mat.END_STONE_BRICKS : brick(x, h, z));
                    }
                }
            for (int side = -1; side <= 1; side += 2) { // light in the corners by the way in, posts at the arch
                spot(b, 15.2, 2.8 * side, 1, Mat.STORMGLASS);
                spot(b, 15.2, 2.8 * side, 2, Mat.STORMGLASS_TIP);
            }
            spot(b, 17.5, 0, 5, Mat.SHELF_CRYSTAL);
            if (fallen) {
                for (int i = -2; i <= 2; i++)
                    for (int j = -2; j <= 2; j++)
                        for (int h = 0; h <= 2; h++) {
                            double r = Math.sqrt(i * i + j * j + h * h * 1.3);
                            if (r > 2.1 + 0.5 * (SkyLayout.unit(SkyLayout.hash(s + 7, i, j, h)) - 0.5)) continue;
                            int x = px(b, 18) + i, z = pz(b, 18) + j;
                            v.set(x, FLOOR + h, z, SkyLayout.unit(SkyLayout.hash(s + 8, i, j, h)) < 0.22 && h > 0 ? Mat.HOARD : r < 1.3 ? Mat.SHELF_CRYSTAL : Mat.VOID_SLATE);
                        }
                spot(b, 16.2, 0, 0, Mat.HOARD); // one always looks out at the way in
                spot(b, 16.2, 0, 1, Mat.HOARD);
                return;
            }
            charts(b);
            for (double[] q : new double[][] {{16.4, -2}, {17.6, -1.2}, {18.4, 1}, {17, 2.2}}) spot(b, q[0], q[1], 0, Mat.SHELF_CRYSTAL);
            for (int side = -1; side <= 1; side += 2) // what is left of the chart cases
                for (int h = 1; h <= (side == 1 ? 3 : 2); h++) spot(b, 19.8, 2.6 * side, h, h == 3 ? Mat.PURPUR_SLAB : Mat.PURPUR_PILLAR);
            spot(b, 19.8, 0, 0, Mat.END_STONE_BRICKS);
            spot(b, 19.8, 0, 1, SkyVolume.cracked(-c, -sn));
        }

        /** The chart room's walls: what the First counted on one side, watch by watch, and the sky they counted it against on the other. */
        private void charts(double b) {
            double c = Math.cos(b), sn = Math.sin(b);
            int[] seen = {0, 1, 1, 2, 3, 4};
            for (int x = -R; x <= R; x++)
                for (int z = -R; z <= R; z++) {
                    double d = x * c + z * sn, w = -x * sn + z * c;
                    int watch = (int) Math.floor(d - 14.4);
                    if (watch < 0 || watch >= seen.length || Math.abs(w) < 3.5 || Math.abs(w) >= 4.5) continue;
                    for (int h = 1; h <= 4; h++) {
                        if (w > 0) v.set(x, FLOOR + h, z, h <= seen[watch] ? Mat.OBSIDIAN : Mat.END_STONE_BRICKS);
                        else v.set(x, FLOOR + h, z, h > 1 && SkyLayout.unit(SkyLayout.hash(s + 12, x, h, z)) < 0.3 ? Mat.SHELF_CRYSTAL : Mat.VOID_SLATE);
                    }
                }
        }

        /**
         * Where the watchers stood between watches, square to the world as the First build: no beds, for they had forgotten how
         * to sit; a niche for each, as tall and as wide as one of them, and a small well in the middle, dry now. Sculk lies in
         * the niches of those who faded.
         */
        private void watchers(double b) {
            double c = Math.cos(b), sn = Math.sin(b);
            int mx = px(b, 16.6), mz = pz(b, 16.6);
            for (int i = -R; i <= R; i++)
                for (int j = -R; j <= R; j++) {
                    int x = mx + i, z = mz + j, wide = Math.max(Math.abs(i), Math.abs(j));
                    double d = x * c + z * sn, w = Math.abs(-x * sn + z * c);
                    boolean in = wide <= 3 && Math.hypot(x, z) > 13.2, way = d > 10.5 && d <= 15 && w < 1.5;
                    if (!in && !way && (wide > 5 || Math.hypot(x, z) < 13.2)) continue;
                    int under = FLOOR - 3 - Math.max(0, Math.min(3, 5 - wide)); // its underside steps in like the bowl's
                    for (int h = under; h <= FLOOR + 6; h++) {
                        if (h > FLOOR && h <= FLOOR + 4 && (in || way)) v.set(x, h, z, null);
                        else if (h == FLOOR && (in || way)) v.set(x, h, z, way && w < 0.6 ? Mat.VOID_SLATE : brick(x, h, z));
                        else if (wide <= 5 && Math.hypot(x, z) >= 13.2 && (v.get(x, h, z) == null || wide >= 4 && h > FLOOR && h < FLOOR + 6) && (h < FLOOR + 6 || wide <= 4))
                            v.set(x, h, z, h < FLOOR - 1 ? Mat.END_STONE : h == FLOOR + 5 || wide == 4 && h == FLOOR + 4 ? Mat.END_STONE_BRICKS : brick(x, h, z));
                    }
                }
            List<int[]> niches = new ArrayList<>();
            for (int k = 0; k < 12; k++) {
                int along = k % 3 * 2 - 2, face = k / 3, i = face == 0 ? 4 : face == 1 ? -4 : along, j = face == 2 ? 4 : face == 3 ? -4 : along;
                double d = (mx + i) * c + (mz + j) * sn, w = Math.abs(-(mx + i) * sn + (mz + j) * c);
                if (d > 16.4 || w > 3 && d > 14.4) niches.add(new int[] {mx + i, mz + j, mx + i - Integer.signum(i) * (face < 2 ? 1 : 0), mz + j - Integer.signum(j) * (face < 2 ? 0 : 1)});
            }
            int still = o.watcher() ? (int) (u(180) * niches.size()) : -1;
            for (int k = 0; k < niches.size(); k++) {
                int[] q = niches.get(k);
                for (int h = 1; h <= 3; h++) v.set(q[0], FLOOR + h, q[1], null);
                boolean faded = k != still && u(181 + k) < 0.5;
                v.set(q[0], FLOOR, q[1], faded ? Mat.SCULK : Mat.CHISELED_BRICKS);
                if (faded && u(190 + k) < 0.6) v.set(q[2], FLOOR, q[3], Mat.SCULK);
                if (k == still) v.set(q[0], FLOOR + 1, q[1], Mat.STILLED);
            }
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++) {
                    if (i != 0 || j != 0) v.set(mx + i, FLOOR + 1, mz + j, Math.abs(i) + Math.abs(j) == 2 ? Mat.END_STONE_BRICKS : Mat.PURPUR_SLAB);
                    v.set(mx + i, FLOOR, mz + j, i == 0 && j == 0 ? Mat.SCULK : Mat.END_STONE_BRICKS);
                }
            v.set(mx, FLOOR + 5, mz, Mat.SHELF_CRYSTAL);
            for (int i = -3; i <= 3; i += 6)
                for (int j = -3; j <= 3; j += 6) {
                    int x = mx + i, z = mz + j;
                    if (Math.hypot(x, z) < 15 || Math.abs(-x * sn + z * c) < 2.4 && x * c + z * sn < 16) continue;
                    v.set(x, FLOOR + 1, z, Mat.STORMGLASS);
                    v.set(x, FLOOR + 2, z, Mat.STORMGLASS_TIP);
                }
        }

        /** One block, {@code d} out at bearing {@code b}, {@code w} across that and {@code h} over the floor. */
        private void spot(double b, double d, double w, int h, Mat m) {
            v.set((int) Math.round(Math.cos(b) * d - Math.sin(b) * w), FLOOR + h, (int) Math.round(Math.sin(b) * d + Math.cos(b) * w), m);
        }

        private double n(int k, double x, double z) {
            return SkyShapes.noise(s + k * 7919L, x + 60, z + 60);
        }

        private double u(int k) {
            return SkyLayout.unit(SkyLayout.mix(s + 1000 + k));
        }

        private static int px(double b, double d) {
            return (int) Math.round(Math.cos(b) * d);
        }

        private static int pz(double b, double d) {
            return (int) Math.round(Math.sin(b) * d);
        }

        /** How far bearing {@code b} lies from {@code of}, radians, 0 to pi. */
        private static double off(double b, double of) {
            return Math.abs(Math.IEEEremainder(b - of, Math.PI * 2));
        }

        private Mat brick(int x, int h, int z) {
            return n(1, (x + h) / 2.6, (z - h) / 2.6) > 0.64 ? Mat.CRACKED_BRICKS : Mat.END_STONE_BRICKS;
        }

        private void ball(double x, double h, double z, double r, Mat m) {
            int cx = (int) Math.round(x), cy = (int) Math.round(h), cz = (int) Math.round(z), q = (int) Math.ceil(r);
            for (int i = -q; i <= q; i++)
                for (int j = -q; j <= q; j++)
                    for (int k = -q; k <= q; k++) if (i * i + j * j + k * k <= r * r) v.set(cx + i, cy + j, cz + k, m);
        }

        /** The bowl's ground at distance {@code d}: the floor, then a tier for each block out, then the rim. */
        private static int ground(double d) {
            return d <= INNER ? FLOOR : Math.min(RIM, FLOOR + (int) Math.ceil(d - INNER));
        }

        /** Whether the bowl has broken away at bearing {@code b}, distance {@code d}: a bite out of its rim and upper tiers. */
        private boolean gone(double b, double d) {
            double bite = off(b, broken) / 0.55;
            return bite < 1 && d > 13.2 + 5 * bite * bite + 1.6 * (n(2, 3 * Math.cos(b * 4), 3 * Math.sin(b * 4) + d / 3) - 0.5);
        }

        private void bowl() {
            int q = (int) OUTER + 1;
            for (int x = -q; x <= q; x++)
                for (int z = -q; z <= q; z++) {
                    double d = Math.hypot(x, z), b = Math.atan2(z, x);
                    if (d > OUTER || gone(b, d)) continue;
                    int top = ground(d);
                    // built from under as from over: rings stepping down to a hub, eight ribs across them, one joint of slate all round
                    double step = Math.max(0, (14 - d) / 2.8);
                    boolean rib = x == 0 || z == 0 || Math.abs(x) == Math.abs(z), worn = d > 3 && n(3, x / 2.8, z / 2.8) > 0.66;
                    int low = (d < 14 ? FLOOR - 3 - DEEPER[(int) step] : top - 3) + (worn ? 1 : 0) - (rib ? 1 : 0);
                    for (int h = low; h <= top; h++)
                        v.set(x, h, z, h == top || rib || h == low && step % 1 < 0.4 ? brick(x, h, z) : h == JOINT && h > low && d < 14 ? Mat.VOID_SLATE : Mat.END_STONE);
                    if (d > INNER && d < TIERS && n(5, x / 3.2, z / 3.2) > 0.74) v.set(x, top, z, Mat.BREATH_MOSS);
                }
        }

        /** The plumb line under the hub: whatever they measured, they measured from straight over the hole. */
        private void plumb() {
            int h = -1;
            for (int q = LOW; q < FLOOR && h == -1; q++) if (v.get(0, q, 0) != null) h = q - 1;
            for (int q = h; q > LOW + 4; q--) v.set(0, q, 0, Mat.CHAIN);
            for (int q = LOW + 1; q <= LOW + 4; q++)
                for (int x = -1; x <= 1; x++)
                    for (int z = -1; z <= 1; z++) {
                        int out = Math.abs(x) + Math.abs(z);
                        if (out == 0 || out == 1 && q > LOW + 1 && q < LOW + 4) v.set(x, q, z, q == LOW + 2 && out == 1 || q == LOW + 1 ? Mat.SHELF_CRYSTAL : Mat.END_STONE_BRICKS);
                    }
        }

        /** The star map laid in the floor: two rings, and constellations of crystal joined by thin lines of slate. */
        private void map() {
            for (int x = -11; x <= 11; x++)
                for (int z = -11; z <= 11; z++) {
                    double d = Math.hypot(x, z);
                    if (Math.abs(d - 9.4) < 0.5 || Math.abs(d - 3.2) < 0.5) v.set(x, FLOOR, z, Mat.VOID_SLATE);
                }
            for (int k = 0; k < 4; k++) {
                double b = u(10) * 6.283 + k * Math.PI / 2, wide = 0.25 + 0.12 * u(11 + k);
                double[][] stars = {{b - wide * 1.6, 8}, {b - wide * 0.5, 5.2 + u(20 + k)}, {b + wide * 0.4, 7 + u(30 + k)}, {b + wide * 1.7, 5.4 + 2 * u(40 + k)}};
                for (int i = 0; i < stars.length; i++) {
                    int x = px(stars[i][0], stars[i][1]), z = pz(stars[i][0], stars[i][1]);
                    if (i > 0) {
                        int wx = px(stars[i - 1][0], stars[i - 1][1]), wz = pz(stars[i - 1][0], stars[i - 1][1]), steps = Math.max(Math.abs(x - wx), Math.abs(z - wz));
                        for (int t = 1; t < steps; t++) v.set(wx + Math.round((x - wx) * t / (float) steps), FLOOR, wz + Math.round((z - wz) * t / (float) steps), Mat.VOID_SLATE);
                    }
                }
                for (double[] at : stars) v.set(px(at[0], at[1]), FLOOR, pz(at[0], at[1]), Mat.SHELF_CRYSTAL);
            }
        }

        /** Twelve hours round the rim: pillars, some snapped, a few still joined by their lintels; none where the stair comes down. */
        private void pillars() {
            int[] tall = new int[12];
            for (int k = 0; k < 12; k++) {
                double b = o.glass() + k * Math.PI / 6, from = Math.IEEEremainder((b - o.spoke()) * o.turn(), Math.PI * 2);
                if (from > -0.2 && from < o.sweep() + 0.25 || gone(b, STAIR) || gone(b, OUTER)) continue;
                tall[k] = k == 0 || u(50 + k) < 0.55 ? 6 : 1 + (int) (u(70 + k) * 4);
                int x = px(b, 18), z = pz(b, 18);
                for (int h = 1; h <= tall[k]; h++) v.set(x, RIM + h, z, h == 1 || h == 6 ? Mat.END_STONE_BRICKS : Mat.BRICK_POST);
                if (k > 0 && u(200 + k) < 0.4) // a watcher stood at this hour until it faded
                    for (int i = -1; i <= 1; i++)
                        for (int j = -1; j <= 1; j++) {
                            int g = ground(Math.hypot(x + i, z + j));
                            if (Math.hypot(x + i, z + j) < 18 && SkyLayout.unit(SkyLayout.hash(s + 13, x + i, k, z + j)) < 0.75 && v.get(x + i, g, z + j) != null && v.get(x + i, g + 1, z + j) == null) v.set(x + i, g, z + j, Mat.SCULK);
                        }
            }
            for (int k = 0; k < 12; k++) {
                if (tall[k] < 6 || tall[(k + 1) % 12] < 6 || u(90 + k) < 0.3) continue;
                for (double t = 0; t <= 1; t += 0.04) {
                    double b = o.glass() + (k + t) * Math.PI / 6;
                    int x = px(b, 18), z = pz(b, 18);
                    v.set(x, RIM + 7, z, brick(x, RIM + 7, z));
                }
            }
        }

        /** The stair from the spoke round and down to the rim. */
        private void stair() {
            int steps = o.from() - RIM;
            double cs = Math.cos(o.spoke()), sn = Math.sin(o.spoke());
            for (int x = -21; x <= 21; x++)
                for (int z = -21; z <= 21; z++) {
                    double d = Math.hypot(x, z), b = Math.atan2(z, x);
                    if (d < 17.4 || d > 19.7) continue;
                    double t = Math.IEEEremainder((b - o.spoke()) * o.turn(), Math.PI * 2) / PACE;
                    if (t < -0.5 || t >= steps || Math.abs(-x * sn + z * cs) < 0.75) continue;
                    int h = o.from() - Math.max(0, (int) t);
                    if (d > 19.2 && n(6, x / 1.5, z / 1.5) > 0.6) continue; // its outer edge is worn
                    int deep = h - RIM <= 4 ? h - RIM : 1 + (int) (2.5 * n(7, x / 2.0, z / 2.0));
                    for (int y = 0; y <= deep; y++) v.set(x, h - y, z, y == 0 ? brick(x, h, z) : y == 1 ? Mat.END_STONE : Mat.VOID_SLATE);
                }
        }

        /** The great glass: a banded tube on two piers, pointing from the rim up at the star, the vault under it. */
        private void greatGlass() {
            double b = o.glass(), c = Math.cos(b), sn = Math.sin(b), ex = 16.5, eh = -8.5, len = Math.hypot(ex, STAR - eh), out = -ex / len, up = (STAR - eh) / len;
            for (int side = -1; side <= 1; side += 2)
                for (double d = 13; d <= 14.2; d += 0.4) {
                    int x = (int) Math.round(c * d - sn * side * 3), z = (int) Math.round(sn * d + c * side * 3);
                    for (int h = FLOOR; h <= -6; h++) if (v.get(x, h, z) == null) v.set(x, h, z, brick(x, h, z));
                }
            for (int x = -R; x <= R; x++)
                for (int z = -R; z <= R; z++)
                    for (int h = -14; h <= 3; h++) {
                        double d = x * c + z * sn, side = -x * sn + z * c;
                        double along = (d - ex) * out + (h - eh) * up, across = -(d - ex) * up + (h - eh) * out, r = Math.hypot(across, side);
                        if (along < 0 || along > 12.5) continue;
                        double wide = along < 2.5 ? 1.7 : along > 10 ? 3.1 : 2.5;
                        if (r > wide) continue;
                        if (r > wide - 1.05) v.set(x, h, z, along > 11.3 || Math.abs(along - 6) < 0.6 ? Mat.PURPUR : Math.abs(along - 2.8) < 0.6 ? Mat.OBSIDIAN : brick(x, h, z));
                        else v.set(x, h, z, along < 1 ? Mat.SHELF_CRYSTAL : along > 10.2 && along < 11.2 ? Mat.MAGENTA_GLASS : null);
                    }
            int x = px(b, VAULT), z = pz(b, VAULT);
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (v.get(x + i, FLOOR, z + j) != null && ground(Math.hypot(x + i, z + j)) == FLOOR) v.set(x + i, FLOOR, z + j, Mat.END_STONE_BRICKS);
            v.set(x, FLOOR, z, Mat.END_STONE_BRICKS);
            for (int h = 2; h <= 3; h++) v.set(x, FLOOR + h, z, null);
            v.set(x, FLOOR + 1, z, Math.abs(x) >= Math.abs(z) ? x > 0 ? Mat.TRIAL_VAULT_WEST : Mat.TRIAL_VAULT_EAST : z > 0 ? Mat.TRIAL_VAULT_NORTH : Mat.TRIAL_VAULT_SOUTH);
        }

        /**
         * The sighting stones: four on the map's floor, each with a notch a star was lined up in from the middle, one of them
         * snapped. In a fight they are what a player gets behind when a Shellward's Glare charges.
         */
        private void sights() {
            int snapped = (int) (u(190) * 4);
            for (int k = 0; k < 4; k++) {
                double b = o.glass() + Math.PI / 4 + k * Math.PI / 2 + 0.3 * (u(191 + k) - 0.5);
                for (int w = -1; w <= 1; w++) {
                    int x = (int) Math.round(Math.cos(b) * SIGHT - Math.sin(b) * w), z = (int) Math.round(Math.sin(b) * SIGHT + Math.cos(b) * w), tall = w == 0 || k == snapped ? 2 : 3;
                    for (int h = 0; h <= tall; h++) v.set(x, FLOOR + h, z, w == 0 && h == tall ? Mat.CHISELED_BRICKS : brick(x, h, z));
                }
            }
        }

        /** Light, the First's urns, and what has broken off. */
        private void things() {
            double b = o.glass();
            for (int k = 0; k < 4; k++) {
                double at = b + (k < 2 ? 0 : Math.PI) + (k % 2 * 2 - 1) * 0.75;
                for (int[] q : new int[][] {{0, 0, 4}, {1, 0, 3}, {0, 1, 2}}) {
                    int x = px(at, 12.4) + q[0], z = pz(at, 12.4) + q[1], g = ground(Math.hypot(x, z));
                    if (v.get(x, g, z) == null) continue;
                    v.set(x, g, z, Mat.END_STONE);
                    for (int h = 1; h <= q[2]; h++) v.set(x, g + h, z, h == q[2] ? Mat.STORMGLASS_TIP : Mat.STORMGLASS);
                }
            }
            for (int k = 0; k < o.urns(); k++) {
                double at = b + (k % 2 == 0 ? 1 : -1) * (0.42 + 0.13 * (k / 2));
                int x = px(at, 11.6), z = pz(at, 11.6), g = ground(Math.hypot(x, z));
                v.set(x, g, z, Mat.END_STONE_BRICKS);
                v.set(x, g + 1, z, Mat.STAR_URN);
                v.set(x, g + 2, z, null);
            }
            // glass for the great glass, cut and never set
            for (int k = 0; k < 3; k++) {
                double at = b + (k == 0 ? 1 : -1) * (0.3 + 0.1 * k);
                int x = px(at, 14.2 + k), z = pz(at, 14.2 + k), g = ground(Math.hypot(x, z));
                if (v.get(x, g, z) != null && v.get(x, g + 1, z) == null && !SkyVolume.kept(v.get(x, g, z))) v.set(x, g + 1, z, k == 1 ? Mat.SHELF_CRYSTAL : Mat.MAGENTA_GLASS);
            }
            List<int[]> bits = new ArrayList<>();
            for (int k = 0; k < 6; k++) bits.add(new int[] {px(broken + (u(110 + k) - 0.5) * 1.1, 17 + 3 * u(120 + k)), RIM - 2 - (int) (u(130 + k) * 12), pz(broken + (u(110 + k) - 0.5) * 1.1, 17 + 3 * u(120 + k))});
            for (int[] p : bits)
                for (int i = 0; i <= 1; i++) for (int j = 0; j <= 1; j++) for (int h = 0; h <= 1; h++)
                    if (SkyLayout.unit(SkyLayout.hash(s + p[0], i, j, h)) < 0.75 && v.get(p[0] + i, p[1] + h, p[2] + j) == null) v.set(p[0] + i, p[1] + h, p[2] + j, h == 1 ? brick(p[0], p[1], p[2]) : Mat.END_STONE);
        }

        /** The armillary sphere round the star: two broken bands set with crystal, and the worlds between them, stopped where they were. */
        private void spheres() {
            double c = Math.cos(o.spoke()), sn = Math.sin(o.spoke());
            for (int k = 0; k < 2; k++) {
                double r = k == 0 ? 15 : 12.5, lean = k == 0 ? Math.PI / 2 : 0.85, ahead = Math.cos(lean), up = Math.sin(lean);
                for (double t = 0; t < Math.PI * 2; t += 0.02) {
                    if (SkyShapes.wobble(s + 300 + k, t) > 0.45) continue;
                    double side = Math.cos(t) * r, f = Math.sin(t) * r, x = -sn * side + c * f * ahead, z = c * side + sn * f * ahead, h = STAR + f * up;
                    int node = (int) Math.round(t / (Math.PI / 6));
                    boolean crystal = Math.abs(t - node * Math.PI / 6) * r < 0.7;
                    ball(x, h, z, 1, crystal ? Mat.SHELF_CRYSTAL : brick((int) x, (int) h, (int) z));
                }
            }
            Mat[] made = {Mat.END_STONE, Mat.PURPUR, Mat.SHELF_CRYSTAL, Mat.BONE};
            for (int k = 0; k < made.length; k++) {
                // off the spoke, so none hangs in the way of who walks in under the star
                double b = o.spoke() + 0.8 + k * 1.45 + 0.4 * u(140 + k), d = 7.2 + 0.9 * k, h = STAR + 5 * (u(150 + k) - 0.35), r = 1.5 + 0.5 * (k % 2) + 0.4 * u(160 + k);
                double x = Math.cos(b) * d, z = Math.sin(b) * d;
                ball(x, h, z, r, made[k]);
                if (k == 1) // one still wears its ring
                    for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) if (Math.abs(Math.hypot(i, j) - 3.6) < 0.5) v.set((int) Math.round(x) + i, (int) Math.round(h), (int) Math.round(z) + j, Mat.PURPUR_SLAB);
            }
        }
    }
}
