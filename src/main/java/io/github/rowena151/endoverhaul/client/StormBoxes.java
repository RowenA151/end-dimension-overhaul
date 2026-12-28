package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import io.github.rowena151.endoverhaul.config.DomainSkyConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.BreathDeck;
import io.github.rowena151.endoverhaul.domain.CloudForm;
import io.github.rowena151.endoverhaul.domain.HeartClouds;
import io.github.rowena151.endoverhaul.domain.SkyBanks;
import io.github.rowena151.endoverhaul.domain.StormBreak;
import io.github.rowena151.endoverhaul.domain.StormWall;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Works out the storm's boxes for {@link BreathSky} (which draws them) and {@link SkyStorms}: each cell of the deck, the
 * Hearts' breath and the far wall broken into boxes, sorted and capped. A rebuild runs to tens of thousands of boxes
 * several times a second, so it runs off the render thread: everything it needs from the game comes in as a
 * {@link Scene}, and all it writes is its own. One thread at a time.
 */
final class StormBoxes {
    /**
     * What one build needs to know, taken on the render thread: the eye, the deck's clock, the domain ({@code cx}, {@code cz},
     * {@code radius}; {@code deck} false: only Hearts), how far to draw ({@code view}, and {@code reach}, what the fogs leave of it), the Hearts near by with the ground over each, how
     * strong the storm is and its height, the fog, how far the eye is over the Starveil, the storm's hole and the strikes
     * coming. {@code key} tells one setting from another. {@code margin}: how far (blocks) the boxes may move against the
     * eye while the build is shown, or 0 for no mesh.
     */
    record Scene(Vec3 cam, double time, double cx, double cz, int radius, float view, boolean fast, BreathDeck.Params deckParams, boolean deck,
            java.util.List<net.minecraft.core.BlockPos> hearts, int[] heartGround, double strength, double base, long seed, float reach, float fogEnd, float[] fog,
            float depthFar, float overVeil, StormBreak.Sky sky, java.util.List<StormGround.Strike> strikes, long gameTime, long key, float margin) {}

    /**
     * The boxes of this build, each {@link #F} floats, far to near. A box: centre (relative to where the camera stood),
     * half-width, colour r g b, opacity, glow, half-height, a phase for its churn, and last, for a far wall mass, how far
     * it was pulled in toward the camera ({@link #wall}; 0 for the deck's own boxes).
     */
    static final int F = 12, WIDE = 3, COLOUR = 4, ALPHA = 7, GLOW = 8, TALL = 9, PHASE = 10, PULL = 11;
    float[] puffs = new float[F * 1024];
    int count;
    /** What the boxes were worked out for; null before the first build. */
    @Nullable
    Scene scene;
    /** How stormy it was (0 calm .. 1 full storm), and whether the eye was over the deck's sheets. */
    float storm;
    boolean above;
    /** The boxes as they go to the graphics card, until {@link #takeMesh} hands them over. */
    @Nullable
    private DeckMesh.Mesh mesh;
    @Nullable
    private ByteBufferBuilder bytes;

    /** The mesh of the last build, for the caller to upload or close; null if there is nothing to draw. */
    @Nullable
    DeckMesh.Mesh takeMesh() {
        DeckMesh.Mesh m = mesh;
        mesh = null;
        return m;
    }

    private void dropMesh() {
        DeckMesh.Mesh m = takeMesh();
        if (m != null) m.close();
    }

    /**
     * The cloud's colours from where no light comes to where it falls full, for a full storm and for calm air: deep violet
     * folds, violet bodies, pale lavender crests. Client render constants, as vanilla's cloud colour is.
     */
    private static final float[][] STORM = {{0.14F, 0.10F, 0.27F}, {0.38F, 0.29F, 0.57F}, {0.76F, 0.68F, 0.92F}}, CALM = {{0.36F, 0.30F, 0.52F}, {0.58F, 0.50F, 0.76F}, {0.86F, 0.80F, 0.97F}};
    /**
     * The End's pale green (End Stone's, the gateway's light): Rowen (2026-12-17) wanted the clouds purple with a green
     * End hue. Whole crowns that stand in the light lean to it ({@code deckCrownGreen}), by way of a pale blue: violet mixed
     * straight with green would only be grey.
     */
    private static final float[] GREEN = {0.56F, 0.92F, 0.74F}, TOWARD_GREEN = {0.56F, 0.64F, 0.92F};

    /**
     * The storm's far wall ({@link StormWall}): from a domain's edge or outside it, the storm past {@code limit} as one big
     * bank of cloud heaped toward the heart, added to the build's list (one more batch of the same boxes, so no extra
     * draw call). What lies farther than the deck's drawing distance is pulled in to it along its line of sight and drawn
     * smaller to match (the boxes have no fog and the far plane is near), taller than its true height by {@code deckWallTowering},
     * and fades toward the sky's colour with distance. Returns the new entry count.
     */
    private int wall(Scene in, Vec3 cam, double time, double cx, double cz, int radius, float limit, double base, Look look, double strength, long seed, float fogEnd, BreathDeck.Params p, int n) {
        float wallOpacity = (float) EndOverhaulConfig.deckWallOpacity();
        if (wallOpacity <= 0 || strength <= 0) return n;
        StormWall.Params wp = EndOverhaulConfig.deckWallParams();
        double camX = cam.x - cx, camZ = cam.z - cz;
        float presence = (float) StormWall.presence(Math.hypot(camX, camZ), radius, wp);
        // A close fog (in a grove's haze or the storm's own) hides the far storm: the boxes are drawn without fog.
        float clear = Math.min(clear(fogEnd, EndOverhaulConfig.deckFogNear()), limit / in.view()); // it too comes back by degrees
        float show = presence * clear * wallOpacity * look.opacity();
        if (show < 0.01F) return n;
        float shell = Math.min(limit, in.depthFar() * 0.8F), haze = (float) EndOverhaulConfig.deckWallHaze(), rise = (float) EndOverhaulConfig.deckWallRise();
        float[] fog = in.fog();
        double flashChance = EndOverhaulConfig.deckWallFlashChance(), start = limit * 0.55;
        StormBreak.Sky sky = in.sky();
        StormBreak.Params bp = DomainSkyConfig.params();
        float high = (float) (1 / Math.max(1, wp.height() * 1.2));
        tilesLeft = TILES_A_BUILD;
        for (int t = 0; t < StormWall.BANDS; t++) {
            double end = StormWall.bandEnd(t, wp), wide = StormWall.tileWidth(t, wp);
            if (end <= start) continue;
            for (int tx = Mth.floor((camX - end) / wide); tx <= Mth.floor((camX + end) / wide); tx++) {
                for (int tz = Mth.floor((camZ - end) / wide); tz <= Mth.floor((camZ + end) / wide); tz++) {
                    // Every tile that touches the domain and holds something of this band.
                    double near = Math.hypot(Math.max(0, Math.abs((tx + 0.5) * wide - camX) - wide / 2), Math.max(0, Math.abs((tz + 0.5) * wide - camZ) - wide / 2));
                    if (near > end || Math.hypot((tx + 0.5) * wide, (tz + 0.5) * wide) > radius + wide * 1.5) continue;
                    double far2 = Math.hypot(Math.abs((tx + 0.5) * wide - camX) + wide / 2, Math.abs((tz + 0.5) * wide - camZ) + wide / 2);
                    if (StormWall.band(t, far2, start, wp) <= 0 && StormWall.band(t, near, start, wp) <= 0 && StormWall.band(t, (near + far2) / 2, start, wp) <= 0) continue;
                    float[] form = tile(new TileKey(seed, t, tx, tz, radius, wp), (int) Math.round(strength * 12));
                    for (int q = 0; q < form.length; q += CloudForm.F) {
                        if (n >= INDEX - 2) return n;
                        double x = form[q], z = form[q + 2], vx = x - camX, vy = base + form[q + 1] - cam.y, vz = z - camZ, d = Math.sqrt(vx * vx + vy * vy + vz * vz);
                        if (vx * form[q + 9] + vy * form[q + 10] + vz * form[q + 11] > 0.2 * d) continue; // its far side
                        double dist = Math.hypot(x, z), whole = sky.whole() ? 1 : StormBreak.at(sky, dist, radius, bp);
                        float a = show * (float) (StormWall.band(t, Math.hypot(vx, vz), start, wp) * StormWall.rim(dist, radius, p.rimFade()) * StormBreak.weight(whole) * whole) * solid(form[q + 5]);
                        if (a < 0.012F) continue;
                        // Pulled in from far off, the bank also stands taller than its true height by deckWallTowering, so it still towers from 600 blocks and more instead of lying low.
                        float k = d > shell ? (float) (shell / d) : 1.0F, lift = (float) Math.pow(k, -rise), up = Mth.clamp(form[q + 1] * high, 0, 1);
                        float far = (float) Mth.clamp(d / wp.reach(), 0.0, 1.0), mist = haze * far * far * (3 - 2 * far);
                        double torn = StormBreak.rim(sky, dist, radius, bp);
                        int o = room(n);
                        scratch[o] = (float) vx * k;
                        scratch[o + 1] = (float) ((base - cam.y) * k + form[q + 1] * k * lift);
                        scratch[o + 2] = (float) vz * k;
                        scratch[o + WIDE] = form[q + 3] * k;
                        paint(o, look, 0.03F + 0.75F * Mth.sqrt(form[q + 6]) * (0.45F + 0.55F * up) + 0.12F * up, 0);
                        for (int c = 0; c < 3; c++) scratch[o + COLOUR + c] += (fog[c] - scratch[o + COLOUR + c]) * mist;
                        scratch[o + ALPHA] = a;
                        scratch[o + GLOW] = (float) StormWall.flash(StormWall.group(seed, t, x, z, wp), time, Math.max(strength * whole, torn), flashChance + DomainSkyConfig.edgeFlashChance() * torn) * (1.0F - 0.4F * up);
                        scratch[o + TALL] = form[q + 4] * k * lift;
                        scratch[o + PHASE] = form[q + 7] * 6.28F;
                        scratch[o + PULL] = k;
                        // Sorted with the cells by its true distance, so it is always drawn behind the deck in front of it.
                        order[n] = key((float) d) | n;
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /** The far wall's tiles as {@link StormWall#tile} built them, kept: they stand still in the world and change only in small steps with the storm. */
    private record TileKey(long seed, int band, int x, int z, int radius, StormWall.Params params) {}

    private record Tile(int strength, float[] boxes) {}

    private static final java.util.LinkedHashMap<TileKey, Tile> TILES = new java.util.LinkedHashMap<>(512, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<TileKey, Tile> e) {
            return size() > 1500;
        }
    };
    /** Tiles one build may still make: the frame waits for the first build, so a new wall comes in over a few of them, its nearest band first. */
    private int tilesLeft;
    private static final int TILES_A_BUILD = 32;

    /** A tile for a storm of {@code strength} (0..12), or as it last was if this build has made enough of them (empty if it never was). */
    private float[] tile(TileKey key, int strength) {
        synchronized (TILES) {
            Tile kept = TILES.get(key);
            if (kept != null && kept.strength() == strength || tilesLeft <= 0) return kept == null ? new float[0] : kept.boxes();
            tilesLeft--;
            float[] made = StormWall.tile(key.seed(), key.band(), key.x(), key.z(), key.radius(), strength / 12.0, key.params());
            TILES.put(key, new Tile(strength, made));
            return made;
        }
    }

    /** Lets go of every kept shape (on leaving a world). */
    static void forget() {
        synchronized (TILES) {
            TILES.clear();
        }
        synchronized (FORMS) {
            FORMS.clear();
        }
    }

    /** The most boxes the far wall may keep beside {@code deck} boxes of the deck's own: half of all, and what the deck leaves of the rest. */
    private static int wallShare(int deck) {
        int cap = EndOverhaulConfig.deckMaxPuffs();
        return cap - Math.min(deck, cap / 2);
    }

    /** The settings of the boxes, read once per build: their grid's width, how solid one is in a thick cloud and in a thin one, and how green the lit crowns are. */
    private double step = CloudForm.STEP;
    private float thickBox = 0.65F, thinBox = 0.3F, greenTint;

    /** A box's opacity where the cloud is so thick (0..1): a cloud thins to single see-through blocks at its rim. */
    private float solid(float thick) {
        return thinBox + (thickBox - thinBox) * thick;
    }

    /** Entry {@code o}'s colour where so much light (0..1) falls, {@code green} (0..1) of the way to the End's green. */
    private void paint(int o, Look look, float light, float green) {
        float t = Mth.clamp(light, 0, 1) * 2;
        float[] from = t < 1 ? look.dark() : look.body(), to = t < 1 ? look.body() : look.lit();
        if (t >= 1) t -= 1;
        for (int c = 0; c < 3; c++) {
            float v = from[c] + (to[c] - from[c]) * t;
            scratch[o + COLOUR + c] = green < 0.35F ? Mth.lerp(green / 0.35F, v, TOWARD_GREEN[c]) : Mth.lerp((green - 0.35F) / 0.65F, TOWARD_GREEN[c], GREEN[c]);
        }
    }

    /** Sort keys: far to near (high 32 bits), and the index (20 bits). */
    private long[] order = new long[1024];
    private float[] scratch = new float[F * 1024];
    private static final long INDEX = (1L << 20) - 1;

    private static long key(float distance) {
        return (long) (Integer.MAX_VALUE - Float.floatToIntBits(distance)) << 32;
    }

    /**
     * How much of box {@code o} shows to an eye over the Starveil at {@code camY}: 1 well under the sheet, 0 at it. A far wall
     * mass was pulled in toward the camera, so it goes by its bearing: gone before it reaches the horizon.
     */
    private float underVeil(int o, double camY, boolean wall) {
        float top = puffs[o + 1] + puffs[o + TALL];
        float t;
        if (wall) t = (-top / Math.max(1.0F, (float) Math.hypot(puffs[o], puffs[o + 2])) - 0.06F) / 0.14F;
        else t = (float) (io.github.rowena151.endoverhaul.config.SkyConfig.veilY() - 4 - (camY + top)) / io.github.rowena151.endoverhaul.config.SkyConfig.veilCloudClear();
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3 - 2 * t);
    }

    /** The storm's one colour as it shows through the Starveil from over it. */
    private static final float[] VEILED = {0.46F, 0.40F, 0.72F};

    /** The scratch offset for entry {@code n}, growing the arrays when full (and never past what the index bits hold). */
    private int room(int n) {
        if ((n + 1) * F > scratch.length) {
            scratch = Arrays.copyOf(scratch, scratch.length * 2);
            order = Arrays.copyOf(order, order.length * 2);
        }
        return n * F;
    }

    /**
     * One cell to draw: where it is from the camera (x, z), its deck height, weight, shape, growth, storm strength, glow and
     * seed. {@code near} is its squared distance across (x, z) and {@code order} the key the build runs the cells by (that
     * plus a quarter of its height off the camera, squared), both worked out once. A deck cell keeps its index and place
     * in the domain ({@code cellX}, {@code cellZ}) and its life (in {@code grow}) instead of its growth, strength and glow,
     * which are worked out only if it is drawn (most cells in reach are past the box budget: at a big domain's heart ~175
     * of ~4,700).
     */
    private record Job(double wx, double wz, double near, double order, double base, double weight, long shape, double grow, double strength, float flash,
            long seed, int index, double cellX, double cellZ) {}

    /** About how many boxes a full storm cell is made of at each level of detail, with 6 block boxes. */
    private static final int[] BOXES_A_CELL = {210, 72, 22, 8, 4};
    /** How far off (blocks) each level of detail ends. */
    private static final double[] DETAIL_TO = {170, 330, 600, 1000};

    /** The level of detail for a cloud {@code d} blocks off ({@code scale}: over 1 keeps fine boxes farther out). */
    static int detail(double d, double scale) {
        int k = 0;
        while (k < DETAIL_TO.length && d > DETAIL_TO[k] * scale) k++;
        return k;
    }

    /**
     * Storm cells' boxes as {@link CloudForm} built them, kept: a cell's shape changes only in small steps as it grows and
     * as the tide turns, and a build uses mostly the last one's.
     */
    private record FormKey(long shape, int grow, int strength, int towers, int detail, double step) {}

    private static final java.util.LinkedHashMap<FormKey, float[]> FORMS = new java.util.LinkedHashMap<>(1024, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<FormKey, float[]> e) {
            return size() > (e.getKey().step() < 5 ? 1200 : 5000); // small blocks: many more of them in a cloud
        }
    };

    private float[] form(long shape, double grow, double strength, double towers, int detail) {
        FormKey key = new FormKey(shape, (int) Math.round(grow * 20), (int) Math.round(strength * 16), (int) Math.round(towers * 100), detail, step);
        synchronized (FORMS) {
            return FORMS.computeIfAbsent(key, k -> CloudForm.build(CloudForm.cell(k.shape(), k.grow() / 20.0, k.strength() / 16.0, towers, 0, 0, 0, 1, new java.util.ArrayList<>()),
                    k.shape(), k.detail(), k.step()));
        }
    }

    /**
     * The deck's cells, nearest across ({@link Job#near}) first, popped one at a time: a binary heap built in linear time,
     * so a build that draws a few hundred out of thousands of cells never sorts them all. At most {@code cap} come out (the
     * nearest {@code deckJobCap}, as the old sort-and-cut kept).
     */
    private static final class NearHeap {
        private final Job[] a;
        private int size, left;

        NearHeap(java.util.List<Job> jobs, int cap) {
            a = jobs.toArray(new Job[0]);
            size = a.length;
            left = Math.max(0, cap);
            for (int i = size / 2 - 1; i >= 0; i--) down(i);
        }

        @javax.annotation.Nullable
        Job peek() {
            return size == 0 || left <= 0 ? null : a[0];
        }

        Job poll() {
            Job top = a[0];
            a[0] = a[--size];
            a[size] = null;
            left--;
            if (size > 0) down(0);
            return top;
        }

        private void down(int i) {
            Job x = a[i];
            while (true) {
                int c = 2 * i + 1;
                if (c >= size) break;
                if (c + 1 < size && a[c + 1].near() < a[c].near()) c++;
                if (a[c].near() >= x.near()) break;
                a[i] = a[c];
                i = c;
            }
            a[i] = x;
        }
    }

    private static final java.util.Comparator<Job> BY_NEAR = java.util.Comparator.comparingDouble(Job::near),
            BY_ORDER = java.util.Comparator.comparingDouble(Job::order);

    /** How a sky's clouds look: their colours from the dark to the light, how opaque they are, how high they stand and how many raise a tower. */
    record Look(float[] dark, float[] body, float[] lit, float opacity, double tall, double towerShare) {}

    /**
     * A cloud's boxes ({@code form}, from {@link CloudForm#build}) with its foot's middle at ({@code x}, {@code y}, {@code z}) from the camera, added to the
     * list from {@code n}: {@code weight} of it is there, {@code flash} its glow, {@code lit} (0..1) of the light falls on it; it fades out at {@code sight}. Returns the new count.
     */
    private int boxes(int n, float[] form, double x, double y, double z, double weight, float flash, Look look, float sight, float lit) {
        float high = (float) (1 / Math.max(1, look.tall()));
        for (int q = 0; q < form.length; q += CloudForm.F) {
            if (n >= INDEX - 2) return n;
            float px = (float) x + form[q], py = (float) y + form[q + 1], pz = (float) z + form[q + 2];
            float d = Mth.sqrt(px * px + pz * pz + py * py);
            // The far side of a thick cloud is not seen through it.
            if (form[q + 5] > 0.8F && px * form[q + 9] + py * form[q + 10] + pz * form[q + 11] > 0.4F * d) continue;
            float a = (float) weight * look.opacity() * Mth.clamp((sight - d) / (sight * 0.35F), 0, 1) * solid(form[q + 5]);
            if (a < 0.012F) continue;
            int o = room(n);
            scratch[o] = px;
            scratch[o + 1] = py;
            scratch[o + 2] = pz;
            scratch[o + WIDE] = form[q + 3];
            // Mostly the light that reaches it; a little more the higher it stands, so towers rise out of the deck's shade.
            float up = Mth.clamp(form[q + 1] * high, 0, 1), light = lit * (0.08F + 0.70F * form[q + 6] + 0.22F * up);
            float crown = Mth.clamp((light - 0.4F) * 2.2F, 0, 1) * Mth.clamp((form[q + 8] - 0.54F) * 5, 0, 1);
            paint(o, look, light, crown * greenTint);
            scratch[o + ALPHA] = a;
            scratch[o + GLOW] = flash * (1 - 0.5F * up);
            scratch[o + TALL] = form[q + 4];
            scratch[o + PHASE] = form[q + 7] * 6.28F;
            scratch[o + PULL] = 0;
            order[n] = key(d) | n;
            n++;
        }
        return n;
    }

    /** The colours of a sky as stormy as {@code storm} (0..1). */
    private static Look look(float storm, double strength, double towerShare) {
        float[][] c = new float[3][3];
        for (int k = 0; k < 3; k++) for (int q = 0; q < 3; q++) c[k][q] = CALM[k][q] + (STORM[k][q] - CALM[k][q]) * storm;
        double calm = EndOverhaulConfig.deckCalmOpacity();
        return new Look(c[0], c[1], c[2], (float) (EndOverhaulConfig.deckOpacity() * (calm + (1 - calm) * storm)), BreathSky.thickness(strength), towerShare);
    }

    private void readBoxes() {
        step = EndOverhaulConfig.deckBoxStep();
        thickBox = (float) EndOverhaulConfig.deckBoxThick();
        thinBox = (float) EndOverhaulConfig.deckBoxThin();
        greenTint = (float) EndOverhaulConfig.deckGreenTint();
    }

    /** The boxes of a bank of the sky layer's drifting storm ({@link SkyStorms}), from its middle: every cell of it run into one cloud. */
    float[] bankForm(SkyBanks.Bank bank, double tall, int detail) {
        java.util.List<CloudForm.Body> bodies = new java.util.ArrayList<>();
        for (SkyBanks.Lobe l : SkyBanks.lobes(bank))
            CloudForm.cell(l.shape(), l.grow(), bank.strength(), io.github.rowena151.endoverhaul.config.SkyStormConfig.towerShare(), l.x(), l.y(), l.z(), tall, bodies);
        return CloudForm.build(bodies, bank.shape(), detail, EndOverhaulConfig.deckBoxStep());
    }

    /**
     * {@code form} ({@link #bankForm}) in the deck's own look, sorted for an eye from which the bank's middle lies at ({@code x}, {@code y}, {@code z}):
     * {@link #F} floats a box, placed from the bank's middle. Not faded with distance (they outlast the eye's moves: {@link SkyStorms} fades the whole bank).
     */
    float[] bankBoxes(SkyBanks.Bank bank, float[] form, double tall, double x, double y, double z) {
        readBoxes();
        greenTint *= (float) io.github.rowena151.endoverhaul.config.SkyStormConfig.green();
        Look look = look((float) bank.strength(), bank.strength(), 0);
        look = new Look(look.dark(), look.body(), look.lit(), look.opacity(), look.tall() * tall, 0);
        int n = boxes(0, form, x, y, z, 1, 0, look, 1.0E9F, 1);
        Arrays.sort(order, 0, n);
        float[] out = new float[n * F];
        for (int k = 0; k < n; k++) {
            int o = k * F;
            System.arraycopy(scratch, (int) (order[k] & INDEX) * F, out, o, F);
            out[o] -= (float) x;
            out[o + 1] -= (float) y;
            out[o + 2] -= (float) z;
        }
        return out;
    }

    /**
     * How far off the storm is drawn: to {@code view}, but only a little past a fog that ends nearer than {@code near}, and as far as ever
     * from over the veil ({@code overVeil}, {@link Starveil#over}, 1). It draws in and opens again by degrees: it did so in one frame, and the
     * whole sky came and went.
     */
    static float reach(float view, float fogEnd, float near, float overVeil) {
        float close = Math.min(view, Math.max(48.0F, fogEnd * 1.5F)), open = clear(fogEnd, near);
        return close * (float) Math.pow(view / close, Math.max(open * open, seen(overVeil)));
    }

    /** How far the storm shows through the veil's sheet from over it: not yet from half way up. */
    private static float seen(float overVeil) {
        return Mth.clamp(overVeil * 2 - 1, 0, 1);
    }

    /** A reach on its way from {@code was} to {@code want}, {@code seconds} on: a fall goes through the whole of the veil's fog in two seconds. */
    static float ease(float was, float want, double seconds) {
        float most = (float) Math.exp(REACH_SPEED * seconds);
        return Mth.clamp(want, was / most, was * most);
    }

    /** From just past a close fog to the whole sky in about a second. */
    private static final double REACH_SPEED = 2.5;

    /** How little a fog that ends {@code fogEnd} off hides of the far storm: 1 from {@code near} on (0: any), 0 at 0.6 of it. */
    private static float clear(float fogEnd, float near) {
        return near <= 0 ? 1 : Mth.clamp((fogEnd - near * 0.6F) / (near * 0.4F), 0, 1);
    }

    /** Works out the boxes of {@code in} ({@link #puffs}, {@link #count}), and the mesh to draw them with where it asks for one. */
    void build(Scene in) {
        Vec3 cam = in.cam();
        double time = in.time(), cx = in.cx(), cz = in.cz(), strength = in.strength(), base = in.base();
        int radius = in.radius();
        float view = in.view();
        boolean fast = in.fast(), deck = in.deck();
        BreathDeck.Params p = in.deckParams();
        java.util.List<net.minecraft.core.BlockPos> hearts = in.hearts();
        long seed = in.seed();
        readBoxes();
        double fastShare = EndOverhaulConfig.deckFastShare();
        // How stormy, 0 (the calm floor) .. 1 (full storm): sets the colours, the density and the churn. With no tide
        // to speak of (deckCalm at or near 1) the sky is simply as stormy as its strength.
        double span = 1 - p.calm();
        float storm = (float) (span < 0.05 ? strength : Mth.clamp((strength - p.calm()) / span, 0.0, 1.0));
        Look look = look(storm, strength, EndOverhaulConfig.deckTowerShare());
        // Only a close fog (a grove's haze, a storm's) pulls the deck in; the End's ordinary fog does not, so the deck
        // reads across the sky like vanilla's clouds and fades softly with distance instead.
        float fogEnd = in.fogEnd();
        // (Over the veil a close fog is a sky bank's, round the eye only: the deck far below keeps its glow.)
        float overVeil = seen(in.overVeil()), limit = in.reach();
        double flashChance = EndOverhaulConfig.deckFlashChance();
        boolean camAbove = cam.y > base + BreathDeck.SHEET_Y;
        int n = 0;
        // Every cell to draw this build: the deck's (when the camera is by a domain) and the Hearts' breath.
        java.util.List<Job> jobs = new java.util.ArrayList<>();
        HeartClouds.Params hp = BreathSky.heartParams();
        double feed = EndOverhaulConfig.heartCloudFeed();
        // Cells farther across than this are left out (squared: no square root per cell).
        double keep2 = (double) (limit + 80) * (double) (limit + 80);
        double deckUp = (base - cam.y) * (base - cam.y) * 0.25;
        // The Hearts' cells have their own share of the cap (nearest kept), so many Hearts can't crowd out the deck and
        // the deck's many cells can't crowd out the Hearts.
        java.util.List<Job> heartJobs = new java.util.ArrayList<>();
        for (int hn = 0; hn < hearts.size(); hn++) {
            net.minecraft.core.BlockPos h = hearts.get(hn);
            long hs = HeartClouds.seed(h.getX(), h.getY(), h.getZ());
            boolean onDeck = deck && Math.hypot(h.getX() + 0.5 - cx, h.getZ() + 0.5 - cz) < radius;
            // a buried Heart (a Heart Hollow's) breathes over the surface above it, not over itself
            double hb = onDeck ? base : Math.max(h.getY(), in.heartGround()[hn]) + EndOverhaulConfig.heartCloudHeight();
            // On the deck a Heart's breath is the deck's storm made heavier; elsewhere as thick as its density.
            double st = onDeck ? Math.min(1.0, strength + feed) : 0.3 + 0.6 * hp.density();
            double up = (hb - cam.y) * (hb - cam.y) * 0.25;
            for (int i = 0; i < hp.cells(); i++) {
                if (fast && BreathDeck.unit(BreathDeck.mix(hs, i), 9) >= fastShare) continue;
                BreathDeck.Cell c = HeartClouds.cell(hs, i, time, hp);
                if (c.weight() <= 0.01) continue;
                double wx = h.getX() + 0.5 + c.x() - cam.x, wz = h.getZ() + 0.5 + c.z() - cam.z;
                double near = wx * wx + wz * wz;
                if (near > keep2) continue;
                heartJobs.add(new Job(wx, wz, near, near + up, hb, c.weight(), c.shape(), HeartClouds.grow(c.life()), st, 0.0F, BreathDeck.mix(hs, i), -1, 0, 0));
            }
        }
        heartJobs.sort(BY_NEAR);
        int heartCap = EndOverhaulConfig.heartCloudJobCap();
        jobs.addAll(heartJobs.size() > heartCap ? heartJobs.subList(0, heartCap) : heartJobs);
        int deckCap = EndOverhaulConfig.deckJobCap();
        java.util.List<Job> deckJobs = new java.util.ArrayList<>();
        double boxesInView = 0;
        StormBreak.Sky sky = deck ? in.sky() : StormBreak.Sky.WHOLE;
        StormBreak.Params bp = DomainSkyConfig.params();
        if (deck) {
            double camR = Math.hypot(cam.x - cx, cam.z - cz), reach = limit + 120;
            int[] lanes = BreathDeck.lanes(camR, Math.atan2(cam.z - cz, cam.x - cx), reach, radius, p);
            int all = BreathDeck.cells(radius, p);
            double most = DomainSkyConfig.deckCrowd();
            double[] window = BreathDeck.lifeWindow(camR, reach, radius, p);
            for (int k = lanes[0]; k <= lanes[1] && deckJobs.size() < deckCap * 2; k++) {
                int i = all > 0 ? k % all : k;
                double life = BreathDeck.life(seed, i, time, p);
                if (life < window[0] - 1.0E-9 || life > window[1] + 1.0E-9) continue;
                if (fast && BreathDeck.unit(BreathDeck.mix(seed, i), 9) >= fastShare) continue; // Clouds: Fast draws fewer
                // Where the storm has come apart its cells are as few and thin as in calmer air, and gone at the last.
                double from = BreathDeck.radiusAt(life, radius, p), crowd = BreathDeck.uncrowd(seed, i, from, radius, most);
                if (crowd <= 0.01) continue;
                double whole = sky.whole() ? 1 : StormBreak.at(sky, from, radius, bp);
                BreathDeck.Cell c = BreathDeck.cell(seed, i, time, radius, strength * whole, p);
                double weight = c.weight() * crowd * StormBreak.weight(whole);
                if (weight <= 0.01) continue;
                double wx = cx + c.x() - cam.x, wz = cz + c.z() - cam.z;
                double near = wx * wx + wz * wz;
                if (near > keep2) continue;
                // Its growth (c.life() kept in grow), strength and glow are worked out once it is drawn.
                boxesInView += BOXES_A_CELL[detail(Math.sqrt(near), 1)];
                deckJobs.add(new Job(wx, wz, near, near + deckUp, base, weight, c.shape(), c.life(), 0, 0.0F, BreathDeck.mix(seed, i), i, c.x(), c.z()));
            }
        }
        // Nearest first, so the box cap below drops far cells, never the near deck (draw order is by each quad's key).
        // By the same distance the boxes sort by (a cell's height off the camera counts a quarter), so the early stop
        // below keeps exactly the boxes a full build would (Hearts off the deck sit at another height). The Hearts' few
        // cells are sorted; the deck's, all at one height (so nearest across is the same order), are taken from a heap as
        // the loop needs them, at most deckJobCap: it stops at the box budget after a few hundred out of thousands, and
        // sorting them all cost more than the rest of the cell list (weak spots 2026-12-18, w3-perf).
        jobs.sort(BY_ORDER);
        // The more cells in view, the nearer in they turn to fewer, bigger boxes, so the box budget reaches the whole sky
        // (in steps, so a cell more or less does not change them all).
        double fit = EndOverhaulConfig.deckMaxPuffs() * Mth.square(step / CloudForm.STEP) / Math.max(1, boxesInView);
        double finer = Mth.clamp(Math.round(Math.sqrt(fit) * 12) / 12.0, 0.25, 1.25) * (fast ? 0.6 : 1) * Mth.lerp(overVeil, 1, 0.42);
        NearHeap deckHeap = new NearHeap(deckJobs, deckCap);
        // Only the nearest deckMaxBlocks boxes are drawn, and the jobs run nearest first, so once a little more than that
        // many are made the rest would only be sorted and thrown away. At a domain's centre (the dragon's perch) every
        // cell in reach converges and the full set ran to ~385k boxes a build, a stall of tens of ms several times a
        // second: the fight felt like low frames while the frame counter stayed high.
        int budget = (int) Math.min(INDEX - 1024, (double) EndOverhaulConfig.deckMaxPuffs() * EndOverhaulConfig.deckBuildHeadroom());
        for (int hi = 0;;) {
            Job next = deckHeap.peek(), job;
            if (hi < jobs.size() && (next == null || jobs.get(hi).order() <= next.order())) job = jobs.get(hi++);
            else if (next != null) job = deckHeap.poll();
            else break;
            if (n >= INDEX - 1024 || n >= budget) break; // a cell adds at most a few hundred boxes
            double wx = job.wx(), wz = job.wz(), cb = job.base(), grow = job.grow(), cs = job.strength();
            float flash = job.flash();
            if (job.index() >= 0) {
                // A deck cell gathers as it leaves the rim and is at its fullest by a third of the way in.
                grow = Math.min(1.0, job.grow() * 3.0 + 0.1) * Math.min(1.0, (radius - Math.hypot(job.cellX(), job.cellZ())) / Math.max(1, p.rimFade()) + 0.15);
                // A Heart's breath feeds the deck round it: its cells there are heavier (V1-F).
                double fed = 0;
                for (net.minecraft.core.BlockPos h : hearts)
                    fed = Math.max(fed, HeartClouds.feed(Math.hypot(cx + job.cellX() - h.getX() - 0.5, cz + job.cellZ() - h.getZ() - 0.5), hp, feed));
                double dist = Math.hypot(job.cellX(), job.cellZ()), torn = StormBreak.rim(sky, dist, radius, bp);
                cs = Math.min(1.0, strength * StormBreak.at(sky, dist, radius, bp) + fed);
                // The hole's torn edge flickers, whatever the tide.
                flash = (float) BreathDeck.flash(seed, job.index(), time, Math.max(cs, torn), flashChance + DomainSkyConfig.edgeFlashChance() * torn);
                // The cloud over a coming strike lights up before the bolt leaves it.
                flash = Math.max(flash, StormGround.cloudGlow(wx + cam.x, wz + cam.z, in.strikes(), in.gameTime()));
            }
            n = boxes(n, form(job.shape(), grow, cs, look.towerShare(), detail(Math.sqrt(job.near()), finer)), wx, cb - cam.y, wz, job.weight(), flash, look, limit, (float) (0.5 + 0.5 * grow)); // young rims lie in the shade of the storm behind them
        }
        if (deck) n = wall(in, cam, time, cx, cz, radius, limit, base, look, strength, seed, fogEnd, p, n);
        Arrays.sort(order, 0, n);
        // Past the cap only the nearest are kept, and the farthest fifth of those fades out by rank, so the cut is a soft
        // falloff, never a hard ring in the sky. The far wall has its own share of the cap (wallShare), so a crowded
        // deck never cuts it away: it is all far, and would go first.
        int cap = EndOverhaulConfig.deckMaxPuffs(), wallN = 0;
        for (int k = 0; k < n; k++) if (scratch[(int) (order[k] & INDEX) * F + PULL] > 0) wallN++;
        int wallKeep = Math.min(wallN, wallShare(n - wallN)), deckN = n - wallN, deckKeep = Math.min(deckN, cap - wallKeep);
        int wallSkip = wallN - wallKeep, deckSkip = deckN - deckKeep, max = wallKeep + deckKeep;
        if (puffs.length < max * F) puffs = new float[Math.max(max * F, puffs.length * 2)];
        int ramp = deckSkip > 0 ? Math.max(1, deckKeep / 5) : 0, wallRamp = wallSkip > 0 ? Math.max(1, wallKeep / 5) : 0;
        // From over the Starveil (docs/22) the storm lies under it: whatever would stand through the sheet thins away.
        float over = in.overVeil();
        int out = 0, deckSeen = 0, wallSeen = 0;
        for (int k = 0; k < n; k++) {
            int from = (int) (order[k] & INDEX) * F;
            boolean wall = scratch[from + PULL] > 0;
            int rank = wall ? wallSeen++ - wallSkip : deckSeen++ - deckSkip;
            if (rank < 0) continue;
            System.arraycopy(scratch, from, puffs, out * F, F);
            if (over > 0) {
                int o = out * F;
                puffs[o + ALPHA] *= 1 - over * (1 - underVeil(o, cam.y, wall));
                // seen through the cloud sea the boxes lose their light and shade: a violet glow, not a heap of blocks
                for (int c = 0; c < 3; c++) puffs[o + COLOUR + c] = Mth.lerp(over * 0.9F, puffs[o + COLOUR + c], VEILED[c]);
            }
            int fade = wall ? wallRamp : ramp;
            if (rank < fade) puffs[out * F + ALPHA] *= (rank + 1) / (float) (fade + 1);
            out++;
        }
        count = out;
        scene = in;
        this.storm = storm;
        above = camAbove;
        dropMesh();
        if (in.margin() > 0) {
            if (bytes == null) bytes = new ByteBufferBuilder(DeckMesh.STRIDE * 4 * 3 * Math.max(1024, count));
            mesh = DeckMesh.write(bytes, puffs, F, count, in.margin(), BreathSky.churn(storm), BreathSky::faceColour);
        }
    }
}
