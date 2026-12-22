package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import io.github.rowena151.endoverhaul.config.DomainSkyConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.BreathDeck;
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
     * {@code radius}; {@code deck} false: only Hearts), how far to draw, the Hearts near by with the ground over each, how
     * strong the storm is and its height, the fog, how far the eye is over the Starveil, the storm's hole and the strikes
     * coming. {@code key} tells one setting from another. {@code margin}: how far (blocks) the boxes may move against the
     * eye while the build is shown, or 0 for no mesh.
     */
    record Scene(Vec3 cam, double time, double cx, double cz, int radius, float view, boolean fast, BreathDeck.Params deckParams, boolean deck,
            java.util.List<net.minecraft.core.BlockPos> hearts, int[] heartGround, double strength, double base, long seed, float fogEnd, float[] fog,
            float depthFar, float overVeil, StormBreak.Sky sky, java.util.List<StormGround.Strike> strikes, long gameTime, long key, float margin) {}

    /**
     * The boxes of this build, each {@link #F} floats, in draw order: cells far to near, and within a cell its
     * layers in the order the camera needs (from above: base, top sheet, towers; from below the reverse). A box:
     * centre (relative to where the camera stood), half-width, colour r g b (how high in the deck), alpha, glow, the
     * sprite (0..3), half-height, how much wider than tall its body was (used while breaking it into boxes), its kind
     * ({@link #LOWER} or {@link #UPPER}) and a phase for its churn. Last, for a far wall mass, how far it was pulled in
     * toward the camera ({@link #wall}; 0 for the deck's own boxes).
     */
    static final int F = 15;
    private static final float LOWER = 0, UPPER = 1;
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
     * Muted violet-grey: the lit tops, the dark bases, for the full storm and for calm air (T22d: the
     * new-moon calm looked like the full-moon storm). A storm is dark-based and dense; calm air thin, pale and grey.
     * Client render constants, as vanilla's cloud colour is.
     */
    private static final float[] TOP = {0.74F, 0.62F, 0.90F}, BASE = {0.30F, 0.21F, 0.44F};
    /** How much of the deck's lit top the far wall's highest heaps reach: the wall reads as a dark bank, lit only at its crown. */
    private static final float WALL_LIGHT = 0.9F;
    private static final float[] CALM_TOP = {0.74F, 0.64F, 0.90F}, CALM_BASE = {0.46F, 0.36F, 0.62F};
    /**
     * The End's pale green (End Stone's, the gateway's light): Rowen (2026-12-17) wanted the clouds purple with a green
     * End hue. Some chips, mostly toward a body's top, lean to it at their own brightness ({@code deckGreenTint}).
     */
    private static final float[] GREEN = {0.66F, 0.88F, 0.62F};

    /** The sheet colour when it is seen from above (its green boxes show only then), else null. */
    private float[] topSheet;

    /**
     * The storm's far wall ({@link StormWall}): from a domain's edge or outside it, the storm past {@code limit} as big
     * dark masses heaped toward the heart, added to the build's list (one more batch of the same sprites, so no extra
     * draw call). A mass farther than the deck's drawing distance is pulled in to it along its line of sight and drawn
     * smaller to match (the sprites have no fog and the far plane is near); it looms a little larger than its true size
     * by {@code deckWallLoom}, and fades toward the sky's colour with distance. Returns the new entry count.
     */
    private int wall(Scene in, Vec3 cam, double time, double cx, double cz, int radius, float limit, double base, float[] top, float[] bottom,
            float opacity, double strength, long seed, float fogEnd, BreathDeck.Params p, int n) {
        float wallOpacity = (float) EndOverhaulConfig.deckWallOpacity();
        if (wallOpacity <= 0) return n;
        StormWall.Params wp = EndOverhaulConfig.deckWallParams();
        double camX = cam.x - cx, camZ = cam.z - cz;
        float presence = (float) StormWall.presence(Math.hypot(camX, camZ), radius, wp);
        // A close fog (in a grove's haze or the storm's own) hides the far storm: the sprites are drawn without fog.
        float fogNear = EndOverhaulConfig.deckFogNear();
        float clear = fogNear <= 0 ? 1.0F : Mth.clamp((fogEnd - fogNear * 0.6F) / (fogNear * 0.4F), 0.0F, 1.0F);
        float show = presence * clear * wallOpacity * opacity;
        if (show < 0.01F) return n;
        float shell = Math.min(limit, in.depthFar() * 0.8F);
        float loom = (float) EndOverhaulConfig.deckWallLoom(), haze = (float) EndOverhaulConfig.deckWallHaze(), rise = (float) EndOverhaulConfig.deckWallRise();
        float[] fog = in.fog();
        double flashChance = EndOverhaulConfig.deckWallFlashChance();
        double start = limit * 0.55;
        StormBreak.Sky sky = in.sky();
        StormBreak.Params bp = DomainSkyConfig.params();
        var masses = StormWall.masses(seed, camX, camZ, radius, start, strength, p.rimFade(), wp);
        // So many of its nearest masses get heaps as leave the farthest standing within the wall's share of all boxes.
        double[] far2 = masses.stream().mapToDouble(m -> Mth.lengthSquared(m.x() - camX, m.z() - camZ)).sorted().toArray();
        int heaped = (int) ((wallShare(n) / WALL_LEVELS - far2.length) / WALL_HEAPS);
        double heapsTo = heaped >= far2.length ? Double.MAX_VALUE : heaped <= 0 ? -1 : far2[heaped];
        for (StormWall.Mass m : masses) {
            if (n >= INDEX - 32) break;
            double vx = m.x() - camX, vy = base + m.y() - cam.y, vz = m.z() - camZ;
            double d = Math.sqrt(vx * vx + vy * vy + vz * vz);
            // Grows in where the near cells thin out, so the two never leave a gap or a seam.
            double dist = Math.hypot(m.x(), m.z()), whole = sky.whole() ? 1 : StormBreak.at(sky, dist, radius, bp);
            float a = show * (float) (m.weight() * StormBreak.weight(whole) * whole) * Mth.clamp((float) ((d - start) / (limit * 0.3)), 0.0F, 1.0F);
            if (a < 0.012F) continue;
            float k = d > shell ? (float) (shell / d) : 1.0F, scale = (float) Math.pow(k, 1.0F - loom);
            wallHeaps = Mth.lengthSquared(vx, vz) < heapsTo ? WALL_HEAPS : 0;
            float far = (float) Mth.clamp(d / wp.reach(), 0.0, 1.0);
            float h = (float) m.rise(), mist = haze * far * far * (3 - 2 * far);
            double torn = StormBreak.rim(sky, dist, radius, bp);
            float glow = (float) StormWall.flash(m.group(), time, Math.max(strength * whole, torn), flashChance + DomainSkyConfig.edgeFlashChance() * torn) * (1.0F - 0.4F * h);
            float[] pr = proto;
            pr[0] = (float) vx * k;
            // Pulled in from far off, a mass also stands taller than its true height by deckWallRise (its height over the
            // deck and its own body), so the bank still towers from 600 blocks and more instead of lying low.
            float lift = (float) Math.pow(k, -rise);
            pr[1] = (float) ((base - cam.y) * k + m.y() * k * lift);
            pr[2] = (float) vz * k;
            pr[3] = (float) m.r() * scale * Mth.sqrt(lift);
            for (int q = 0; q < 3; q++) {
                float c = bottom[q] + (top[q] - bottom[q]) * h * WALL_LIGHT;
                pr[4 + q] = c + (fog[q] - c) * mist;
            }
            pr[7] = a;
            pr[8] = glow;
            pr[11] = (float) m.stretch() / lift;
            pr[12] = m.heap() ? UPPER : LOWER;
            pr[14] = k;
            pr[13] = (float) (BreathDeck.unit(m.seed(), 13) * Math.PI * 2);
            // Sorted with the cells by its true distance (so it is always drawn behind the deck in front of it); a
            // heap after the bank's foot under it.
            long key = (long) (Integer.MAX_VALUE - Float.floatToIntBits((float) d)) << 32;
            n = chips(n, m.seed(), d, limit, false, key | ((m.heap() ? 2L : 0L) << 30), 0, false);
        }
        return n;
    }

    /** The most boxes the far wall may keep beside {@code deck} boxes of the deck's own: half of all, and what the deck leaves of the rest. */
    private static int wallShare(int deck) {
        int cap = EndOverhaulConfig.deckMaxPuffs();
        return cap - Math.min(deck, cap / 2);
    }

    /** The chip settings, read once per build. */
    private double chipSize = 12, chipDensity = 1.2, chipOpacity = 0.95, chipHeight = 0.5, greenTint;

    /**
     * Entry {@code o}'s colour: {@code from} (its first three values) brightened by {@code lit}, then leaned by
     * {@code green} (0..1) toward the End's green at the same brightness.
     */
    private void tint(int o, float[] from, float lit, float green) {
        float r = from[from == proto ? 4 : 0] * lit, g = from[from == proto ? 5 : 1] * lit, b = from[from == proto ? 6 : 2] * lit;
        float lum = 0.3F * r + 0.59F * g + 0.11F * b, k = 1.15F * lum / (0.3F * GREEN[0] + 0.59F * GREEN[1] + 0.11F * GREEN[2]);
        scratch[o + 4] = Math.min(1.0F, r + (GREEN[0] * k - r) * green);
        scratch[o + 5] = Math.min(1.0F, g + (GREEN[1] * k - g) * green);
        scratch[o + 6] = Math.min(1.0F, b + (GREEN[2] * k - b) * green);
    }

    /** The body being broken into chips: filled in as one puff would be, then {@link #chips} scatters it. */
    private final float[] proto = new float[F];

    /**
     * Breaks one cloud body ({@link #proto}: centre, radius, colour, alpha and the rest as for one puff) into chips, as
     * entries from {@code n}: soft-edged boxes, lined up with the world, scattered through the body's volume (wider
     * than tall by its stretch), a little lighter at the top, varied in shade and some of them green, and only partly
     * opaque, so a body is dense where many overlap and loose and see-through at its edge. Past half the drawing
     * distance (and with Clouds: Fast) fewer, bigger chips stand for the same body. Positions come from {@code seed},
     * so a body keeps its chips from build to build. Each chip's sort key is {@code keyHi} with the index, and with
     * {@code withNear} also its own distance within the cell (a quarter block steps, 256 blocks either side of
     * {@code cellD}). Returns the new entry count.
     */
    private int chips(int n, long seed, double d, float limit, boolean fast, long keyHi, float cellD, boolean withNear) {
        double r = proto[3], st = Math.max(0.2, proto[11]);
        double hs = Math.max(chipSize * 0.5, r * 0.35);
        int all = Mth.clamp((int) Math.round(chipDensity * r * r * st / (hs * hs)), 1, 12), keep = all;
        if (d > limit * 0.75) keep = 1;
        else if (d > limit * 0.5) keep = Math.max(1, Math.round(all * 0.4F));
        if (fast) keep = Math.max(1, keep / 2);
        if (keep < all) hs = Math.min(r * 1.1, hs * Math.sqrt((double) all / keep));
        double rh = Math.max(0, r * Math.sqrt(st) * 0.8 - hs * 0.4), rv = r / Math.sqrt(st) * 0.45;
        float a = proto[7] * (float) (keep == 1 ? Math.max(chipOpacity, 0.85) : chipOpacity);
        // Weak spots 2026-12-18: a far wall mass drawn as one chip was a flat box as wide as the whole mass, so the far
        // storm lay low. Now it keeps the mass's proportions: a wide one stays one box, a tall one (a tower) is a stack
        // of two or three billows narrowing upward, so the bank towers in lumps and never as a palisade of columns.
        if (keep == 1 && proto[14] > 0) return wallChips(n, seed, r, st, a, keyHi);
        for (int j = 0; j < keep; j++) {
            if (n >= INDEX - 2) return n;
            long cs = BreathDeck.mix(seed, j);
            double turn = BreathDeck.unit(cs, 1) * Math.PI * 2, out = Math.sqrt(BreathDeck.unit(cs, 2)) * rh;
            double dy = (BreathDeck.unit(cs, 3) * 2 - 1) * rv;
            int o = room(n);
            System.arraycopy(proto, 0, scratch, o, F);
            scratch[o] += (float) (Math.cos(turn) * out);
            scratch[o + 1] += (float) dy;
            scratch[o + 2] += (float) (Math.sin(turn) * out);
            scratch[o + 3] = (float) (hs * (0.8 + 0.4 * BreathDeck.unit(cs, 4)));
            // Lighter toward the body's top, and each chip a shade apart from its neighbours, as layered cloud is.
            double up = rv > 0 ? dy / rv : 0;
            float lit = (float) ((1 + 0.14 * up) * (0.9 + 0.2 * BreathDeck.unit(cs, 5)));
            // Violet and green don't blend (half and half is grey): a share of the chips, more of them near the top, go
            // clearly green and the rest stay violet, so both hues read side by side as they do in End Stone and chorus. Whole
            // crowns of heaps catch it together, a few strays round them: strewn evenly it looked like patchwork.
            double gu = BreathDeck.unit(cs, 9) * 0.35 + BreathDeck.unit(seed, 9) * 0.65;
            // (Only in a body's upper half: a green box low down reads as a dark smudge from below.)
            tint(o, proto, lit, (float) (withNear && up > 0 && gu < 0.2 + 0.3 * up ? greenTint : 0.0)); // not on the far wall's big masses
            scratch[o + 7] = a;
            scratch[o + 9] = (int) (BreathDeck.unit(cs, 6) * 4) & 3;
            scratch[o + 10] = (float) (scratch[o + 3] * chipHeight * (0.85 + 0.3 * BreathDeck.unit(cs, 7)));
            scratch[o + 13] = proto[13] + j * 1.3F;
            long key = keyHi;
            if (withNear) {
                float x = scratch[o], y = scratch[o + 1], z = scratch[o + 2];
                double cd = Math.sqrt(x * x + z * z + y * y * 0.25);
                key |= Math.max(0, Math.min(1023, 1023 - (long) ((cd - cellD + 128) * 4))) << 20;
            }
            order[n] = key | n;
            n++;
        }
        return n;
    }

    /**
     * A cell's top sheet as a layer of flat boxes: a jittered grid lined up with the world, thinning toward the
     * sheet's ragged edge (far off, half as many and twice the size). Returns the new entry count.
     */
    private int sheetChips(int n, long seed, double px, double py, double pz, double half, float[] col, float a, double d, float limit, boolean fast,
            long key, float cellD) {
        double size = chipSize * 0.8;
        if (d > limit * 0.75) size *= 3;
        else if (d > limit * 0.5 || fast) size *= 2;
        double step = size * 2.0;
        int k = Math.max(1, (int) Math.ceil(half / step));
        // From below the sheets are only a thin veil over the boxes' undersides, so these stay distinct.
        float chipA = a * (float) chipOpacity * (topSheet != null ? 0.85F : 0.45F);
        for (int gx = -k; gx <= k; gx++)
            for (int gz = -k; gz <= k; gz++) {
                long cs = BreathDeck.mix(seed, (gx + 64) * 131 + gz + 64);
                double x = (gx + (BreathDeck.unit(cs, 1) - 0.5) * 0.5) * step, z = (gz + (BreathDeck.unit(cs, 2) - 0.5) * 0.5) * step;
                double edge = Mth.clamp((half * (0.85 + 0.25 * BreathDeck.unit(cs, 3)) - Math.sqrt(x * x + z * z)) / (half * 0.35), 0.0, 1.0);
                if (edge <= 0.02) continue;
                if (n >= INDEX - 2) return n;
                int o = room(n);
                scratch[o] = (float) (px + x);
                scratch[o + 1] = (float) (py + (BreathDeck.unit(cs, 4) - 0.5) * 1.5);
                scratch[o + 2] = (float) (pz + z);
                scratch[o + 3] = (float) (size * (0.85 + 0.3 * BreathDeck.unit(cs, 5)));
                float lit = (float) (0.92 + 0.16 * BreathDeck.unit(cs, 6));
                double gu = BreathDeck.unit(cs, 8);
                tint(o, col, lit, (float) (col == topSheet && gu < 0.08 ? greenTint * 0.9 : 0.0));
                scratch[o + 7] = chipA * (float) edge;
                scratch[o + 8] = 0;
                scratch[o + 9] = (int) (BreathDeck.unit(cs, 7) * 4) & 3;
                scratch[o + 10] = (float) Math.max(1.0, scratch[o + 3] * chipHeight * 0.4);
                scratch[o + 12] = LOWER;
                scratch[o + 13] = (float) (BreathDeck.unit(cs, 9) * Math.PI * 2);
                scratch[o + 14] = 0;
                // Far to near within the sheet too: the boxes write depth in the clouds' layer, so a nearer one drawn
                // first would cut its soft edge out of a farther one.
                double cd = Math.sqrt((px + x) * (px + x) + (pz + z) * (pz + z) + py * py * 0.25);
                order[n] = key | (Math.max(0, Math.min(1023, 1023 - (long) ((cd - cellD + 128) * 4))) << 20) | n;
                n++;
            }
        return n;
    }

    /** Sort keys: the cell's distance (high 32 bits), the layer (2 bits), the puff's distance in its cell (10 bits), the index (20 bits). */
    private long[] order = new long[1024];
    private float[] scratch = new float[F * 1024];
    private static final long INDEX = (1L << 20) - 1;

    /** A far wall mass as chips with its own proportions (see {@link #chips}): each level a body with smaller heaps on its shoulders, so no level is a bare block. */
    private int wallChips(int n, long seed, double r, double st, float a, long keyHi) {
        double halfW = r * Math.sqrt(st) * 0.62, height = r / Math.sqrt(st) * 1.24;
        int stack = st >= 0.85 ? 1 : Mth.clamp((int) Math.round(1.1 / st), 2, 3);
        double bottom = proto[1] - height * 0.5, step = height / stack;
        for (int i = 0; i < stack && n < INDEX - 2 - WALL_HEAPS; i++) {
            long cs = BreathDeck.mix(seed, i + 40);
            double t = stack == 1 ? 0 : i / (double) (stack - 1);
            double w = halfW * (1.1 - 0.4 * t) * (0.85 + 0.3 * BreathDeck.unit(cs, 1)), turn = BreathDeck.unit(cs, 6) * Math.PI * 2;
            double x = (BreathDeck.unit(cs, 2) - 0.5) * halfW * 0.5 * t, z = (BreathDeck.unit(cs, 3) - 0.5) * halfW * 0.5 * t, y = bottom + (i + 0.5) * step;
            double tall = Math.min(w * 1.2, step * 0.5 * (stack == 1 ? 1.0 : 1.3));
            float lit = (float) ((1 + 0.12 * t) * (0.92 + 0.16 * BreathDeck.unit(cs, 5)));
            n = wallChip(n, cs, x, y, z, wallHeaps > 0 ? w * 0.85 : w, tall, lit, a, keyHi, i * 1.3F);
            for (int k = 0; k < wallHeaps; k++) {
                long hs = BreathDeck.mix(cs, 70 + k);
                double at = turn + (k + 0.6 * BreathDeck.unit(hs, 1)) * Math.PI * 2 / wallHeaps, size = 0.35 + 0.25 * BreathDeck.unit(hs, 2);
                n = wallChip(n, hs, x + Math.cos(at) * w * 0.7, y + tall * (BreathDeck.unit(hs, 3) * 1.3 - 0.35), z + Math.sin(at) * w * 0.7, w * size,
                        Math.min(w * size, tall * (0.5 + 0.3 * BreathDeck.unit(hs, 4))), lit * (float) (0.94 + 0.14 * BreathDeck.unit(hs, 5)), a, keyHi, i * 1.3F + k + 1);
            }
        }
        return n;
    }

    /** Heaps on each level of a far wall mass at most, and on the one being made; about how many levels a mass has. */
    private static final int WALL_HEAPS = 3;
    private static final double WALL_LEVELS = 1.6;
    private int wallHeaps;

    private int wallChip(int n, long seed, double x, double y, double z, double halfWidth, double halfHeight, float lit, float a, long keyHi, float phase) {
        int o = room(n);
        System.arraycopy(proto, 0, scratch, o, F);
        scratch[o] += (float) x;
        scratch[o + 1] = (float) y;
        scratch[o + 2] += (float) z;
        scratch[o + 3] = (float) halfWidth;
        scratch[o + 10] = (float) halfHeight;
        tint(o, proto, lit, 0.0F);
        scratch[o + 7] = a;
        scratch[o + 9] = (int) (BreathDeck.unit(seed, 6) * 4) & 3;
        scratch[o + 13] = proto[13] + phase;
        order[n] = keyHi | n;
        return n + 1;
    }

    /**
     * How much of box {@code o} shows to an eye over the Starveil at {@code camY}: 1 well under the sheet, 0 at it. A far wall
     * mass was pulled in toward the camera, so it goes by its bearing: gone before it reaches the horizon.
     */
    private float underVeil(int o, double camY, boolean wall) {
        float top = puffs[o + 1] + puffs[o + 10];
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

    /** About how many boxes a storm cell near by is made of. */
    private static final double BOXES_A_CELL = 130;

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

    /** How a sky's cells are coloured and how thick they are: its lit tops and dark bases, how stormy (0..1), and the deck's opacities and tower numbers. */
    record Look(float[] top, float[] bottom, float storm, float opacity, float sheetOpacity, double tall, double towerShare) {}

    /**
     * One storm cell as boxes, added to the list from {@code n}: its centre from the camera ({@code wx}, {@code up},
     * {@code wz}), how much of it is there, its shape, growth and storm strength, its glow and its seed. Its boxes grow
     * fewer and bigger toward {@code limit} and fade out at {@code sight}. Returns the new count.
     */
    private int cellBoxes(int n, double wx, double wz, double up, double weight, long shape, double grow, double cs, float flash, long cellSeed, Look look,
            float limit, float sight, boolean fast) {
        float[] top = look.top(), bottom = look.bottom();
        float storm = look.storm(), opacity = look.opacity(), sheetOpacity = look.sheetOpacity();
        double tall = look.tall(), towerShare = look.towerShare();
        boolean above = up < -BreathDeck.SHEET_Y;
        int lowRank = above ? 0 : 2, upRank = above ? 2 : 0;
        float[] sheetCol = new float[3];
        for (int q = 0; q < 3; q++) sheetCol[q] = bottom[q] + (top[q] - bottom[q]) * (above ? 0.8F : 0.3F);
        topSheet = above ? sheetCol : null;
        // Cells sort far to near by their centre; a cell's own quads keep its layer order.
        float cellD = (float) Math.sqrt(wx * wx + wz * wz + up * up * 0.25);
        long cellKey = (long) (Integer.MAX_VALUE - Float.floatToIntBits(cellD)) << 32;
        int sheetNo = 0;
        if (sheetOpacity > 0)
            for (BreathDeck.Sheet sh : BreathDeck.sheets(shape, grow, cs)) {
                sheetNo++;
                double px = wx + sh.x(), pz = wz + sh.z(), py = up + sh.y();
                double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
                float fade = (float) Mth.clamp((sight - d) / (sight * 0.3), 0.0, 1.0);
                float a = (float) (weight * sh.density()) * fade * sheetOpacity * opacity;
                if (a < 0.012F) continue;
                // the sheet: the middle layer
                n = sheetChips(n, BreathDeck.mix(cellSeed, 900 + sheetNo), px, py, pz, sh.half(), sheetCol, a, d, limit, fast,
                        cellKey | (1L << 30), cellD);
            }
        int j = 0;
        boolean fringeFar = wx * wx + wz * wz > limit * 0.4 * (limit * 0.4);
        for (BreathDeck.Puff puff : BreathDeck.puffs(shape, grow, cs, towerShare)) {
            j++;
            if (fast && !puff.core()) continue;
            // Far off the thin fringe puffs are lost in the body anyway: leave them out to spend the cap near by.
            if (!puff.core() && fringeFar) continue;
            double px = wx + puff.x(), pz = wz + puff.z(), py = up + puff.y();
            double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
            float fade = (float) Mth.clamp((sight - d) / (sight * 0.3), 0.0, 1.0);
            float a = (float) weight * fade * (puff.core() ? opacity : opacity * 0.45F);
            if (a < 0.012F) continue;
            float[] pr = proto;
            // How high in the deck it sits (0 underside .. 1 tower top): the colour runs from the dark base up.
            // A storm's base is dark well up into the body; calm air's lightens quickly (pale, thin).
            float h = (float) Math.pow(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0), 0.5 + 0.7 * storm);
            // A tower standing out of the deck catches the light, seen from above: at least as lit as the deck's top.
            if (puff.upper() && above) h = 0.75F + 0.25F * (float) Math.sqrt(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0));
            float shade = 0.9F + 0.2F * puff.shade();
            pr[0] = (float) px;
            pr[1] = (float) py;
            pr[2] = (float) pz;
            pr[3] = (float) puff.r();
            pr[4] = (bottom[0] + (top[0] - bottom[0]) * h) * shade;
            pr[5] = (bottom[1] + (top[1] - bottom[1]) * h) * shade;
            pr[6] = (bottom[2] + (top[2] - bottom[2]) * h) * shade;
            pr[7] = a;
            pr[8] = flash * (1.0F - h * 0.6F);
            pr[11] = (float) puff.stretch();
            pr[12] = puff.upper() ? UPPER : LOWER;
            pr[14] = 0;
            pr[13] = (float) (puff.shade() * Math.PI * 2 + j);
            // Within the cell: its layer, then far to near by each chip's own distance (see chips).
            long rank = puff.upper() ? upRank : lowRank;
            // Seeded by the puff's own shade (fixed for the puff whatever else the cell adds), not its place in the list.
            n = chips(n, BreathDeck.mix(cellSeed, Float.floatToIntBits(puff.shade())), d, limit, fast, cellKey | (rank << 30), cellD, true);
        }
        return n;
    }

    /** The colours of a sky as stormy as {@code storm} (0..1). */
    private static Look look(float storm, double strength, double towerShare) {
        float[] top = new float[3], bottom = new float[3];
        for (int c = 0; c < 3; c++) {
            top[c] = CALM_TOP[c] + (TOP[c] - CALM_TOP[c]) * storm;
            bottom[c] = CALM_BASE[c] + (BASE[c] - CALM_BASE[c]) * storm;
        }
        double calm = EndOverhaulConfig.deckCalmOpacity();
        return new Look(top, bottom, storm, (float) (EndOverhaulConfig.deckOpacity() * (calm + (1 - calm) * storm)), (float) EndOverhaulConfig.deckSheetOpacity(),
                BreathSky.thickness(strength), towerShare);
    }

    private void readChips() {
        chipSize = EndOverhaulConfig.deckChipSize();
        chipDensity = EndOverhaulConfig.deckChipDensity();
        chipOpacity = EndOverhaulConfig.deckChipOpacity();
        chipHeight = EndOverhaulConfig.deckChipHeight();
        greenTint = EndOverhaulConfig.deckGreenTint();
    }

    /**
     * A bank of the sky layer's drifting storm ({@link SkyStorms}) as boxes in the deck's own look, sorted for an eye from
     * which the bank's middle lies at ({@code x}, {@code y}, {@code z}): {@link #F} floats each, placed from the bank's middle. Not faded with distance
     * (they outlast the eye's moves: {@link SkyStorms} fades the whole bank).
     */
    float[] bankBoxes(SkyBanks.Bank bank, double tall, double x, double y, double z, float limit, boolean fast) {
        readChips();
        greenTint *= io.github.rowena151.endoverhaul.config.SkyStormConfig.green();
        Look look = look((float) bank.strength(), bank.strength(), io.github.rowena151.endoverhaul.config.SkyStormConfig.towerShare());
        int n = 0;
        for (SkyBanks.Lobe l : SkyBanks.lobes(bank))
            n = cellBoxes(n, x + l.x(), z + l.z(), y + l.y(), 1.0, l.shape(), l.grow(), bank.strength(), 0.0F, l.shape(), look, limit, Float.MAX_VALUE, fast);
        Arrays.sort(order, 0, n);
        float[] out = new float[n * F];
        for (int k = 0; k < n; k++) {
            int o = k * F;
            System.arraycopy(scratch, (int) (order[k] & INDEX) * F, out, o, F);
            out[o] -= (float) x;
            // Heaped taller than the deck, its boxes with it (they stay a little flatter than cubes).
            out[o + 1] = (out[o + 1] - (float) y) * (float) tall;
            out[o + 10] *= 1.4F;
            out[o + 2] -= (float) z;
        }
        return out;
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
        readChips();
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
        boolean overVeil = cam.y > io.github.rowena151.endoverhaul.config.SkyConfig.veilTop() && in.overVeil() > 0;
        float limit = !overVeil && fogEnd < EndOverhaulConfig.deckFogNear() ? Math.min(view, Math.max(48.0F, fogEnd * 1.5F)) : view;
        double flashChance = EndOverhaulConfig.deckFlashChance();
        boolean camAbove = cam.y > base + BreathDeck.SHEET_Y;
        // Each cell's layers in the order the camera needs: from above base, sheet, towers; from below the reverse.
        // (Each cell's sheet colour and layer order are worked out with it below: from above a sheet is its top, lit a
        // little under the tower tops; from below the deck's dark base.)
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
        double cellsInView = 0;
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
                cellsInView += weight;
                deckJobs.add(new Job(wx, wz, near, near + deckUp, base, weight, c.shape(), c.life(), 0, 0.0F, BreathDeck.mix(seed, i), i, c.x(), c.z()));
            }
        }
        // Nearest first, so the chip cap below drops far cells, never the near deck (draw order is by each quad's key).
        // By the same distance the boxes sort by (a cell's height off the camera counts a quarter), so the early stop
        // below keeps exactly the boxes a full build would (Hearts off the deck sit at another height). The Hearts' few
        // cells are sorted; the deck's, all at one height (so nearest across is the same order), are taken from a heap as
        // the loop needs them, at most deckJobCap: it stops at the box budget after a few hundred out of thousands, and
        // sorting them all cost more than the rest of the cell list (weak spots 2026-12-18, w3-perf).
        jobs.sort(BY_ORDER);
        // The more cells in view, the nearer in they turn to fewer, bigger boxes, so the box budget reaches the whole sky
        // (in steps, so a cell more or less does not change them all).
        float lod = limit * (float) Mth.clamp(Math.round(Math.sqrt(EndOverhaulConfig.deckMaxPuffs() / (Math.max(1, cellsInView) * BOXES_A_CELL)) * 16) / 16.0, 0.25, 1.0);
        NearHeap deckHeap = new NearHeap(deckJobs, deckCap);
        // Only the nearest deckMaxBoxes chips are drawn, and the jobs run nearest first, so once a little more than that
        // many are made the rest would only be sorted and thrown away. At a domain's centre (the dragon's perch) every
        // cell in reach converges and the full set ran to ~385k chips a build, a stall of tens of ms several times a
        // second: the fight felt like low frames while the frame counter stayed high.
        int budget = (int) Math.min(INDEX - 1024, (double) EndOverhaulConfig.deckMaxPuffs() * EndOverhaulConfig.deckBuildHeadroom());
        for (int hi = 0;;) {
            Job next = deckHeap.peek(), job;
            if (hi < jobs.size() && (next == null || jobs.get(hi).order() <= next.order())) job = jobs.get(hi++);
            else if (next != null) job = deckHeap.poll();
            else break;
            if (n >= INDEX - 1024 || n >= budget) break; // a cell adds at most a few hundred chips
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
            n = cellBoxes(n, wx, wz, cb - cam.y, job.weight(), job.shape(), grow, cs, flash, job.seed(), look, lod, limit, fast);
        }
        if (deck) n = wall(in, cam, time, cx, cz, radius, limit, base, look.top(), look.bottom(), look.opacity(), strength, seed, fogEnd, p, n);
        Arrays.sort(order, 0, n);
        // Past the cap only the nearest are kept, and the farthest fifth of those fades out by rank, so the cut is a soft
        // falloff, never a hard ring in the sky. The far wall has its own share of the cap (wallShare), so a crowded
        // deck never cuts it away: it is all far, and would go first.
        int cap = EndOverhaulConfig.deckMaxPuffs(), wallN = 0;
        for (int k = 0; k < n; k++) if (scratch[(int) (order[k] & INDEX) * F + 14] > 0) wallN++;
        int wallKeep = Math.min(wallN, wallShare(n - wallN)), deckN = n - wallN, deckKeep = Math.min(deckN, cap - wallKeep);
        int wallSkip = wallN - wallKeep, deckSkip = deckN - deckKeep, max = wallKeep + deckKeep;
        if (puffs.length < max * F) puffs = new float[Math.max(max * F, puffs.length * 2)];
        int ramp = deckSkip > 0 ? Math.max(1, deckKeep / 5) : 0, wallRamp = wallSkip > 0 ? Math.max(1, wallKeep / 5) : 0;
        // From over the Starveil (docs/22) the storm lies under it: whatever would stand through the sheet thins away.
        float over = in.overVeil();
        int out = 0, deckSeen = 0, wallSeen = 0;
        for (int k = 0; k < n; k++) {
            int from = (int) (order[k] & INDEX) * F;
            boolean wall = scratch[from + 14] > 0;
            int rank = wall ? wallSeen++ - wallSkip : deckSeen++ - deckSkip;
            if (rank < 0) continue;
            System.arraycopy(scratch, from, puffs, out * F, F);
            if (over > 0) {
                int o = out * F;
                puffs[o + 7] *= 1 - over * (1 - underVeil(o, cam.y, wall));
                // seen through the cloud sea the boxes lose their light and shade: a violet glow, not a heap of blocks
                for (int c = 0; c < 3; c++) puffs[o + 4 + c] = Mth.lerp(over * 0.9F, puffs[o + 4 + c], VEILED[c]);
            }
            int fade = wall ? wallRamp : ramp;
            if (rank < fade) puffs[out * F + 7] *= (rank + 1) / (float) (fade + 1);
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
