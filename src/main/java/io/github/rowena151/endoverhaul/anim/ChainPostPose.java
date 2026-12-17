package io.github.rowena151.endoverhaul.anim;

/**
 * Pure maths for a Chain Post's idle life (no Minecraft types): where its four chains lie at a moment, how bright each
 * link glows and how the heart crystal beats.
 *
 * <p>At rest the chains rise from the four corner bosses and lean out like an open claw, swaying slowly, each out of
 * step with the others and with neighbouring posts. A glow pulse climbs each chain now and then. When a player comes
 * close ({@code stir}) the chains perk up, lean toward them and sway quicker; when a player fall-flies within the post's
 * reach ({@code strain}) they reach for the flier, taut, shivering, every link lit.
 *
 * <p>Coordinates are in block units relative to the post's block origin; y is up.
 */
public final class ChainPostPose {
    private ChainPostPose() {}

    public static final int CHAINS = 4;
    public static final int SEGMENTS = 5;
    /** Length of one segment (one link-and-a-half on the texture): 4 px. */
    public static final float SEGMENT = 0.25F;
    /** The chains run from the top of the corner bosses, 3.5 px in from each corner, 12.5 px up. */
    public static final float BASE_OFFSET = 4.5F / 16F, BASE_Y = 12.5F / 16F;
    /** Rest lean from vertical at the base, and the extra lean each segment adds (degrees): an open claw. */
    static final float PITCH0 = 14F, PITCH_STEP = 5.5F;

    /**
     * Fills {@code out[chain][joint][xyz]} (joints 0..SEGMENTS) with the pose at {@code time} seconds.
     *
     * @param phase  per-post offset (radians), so a stand of posts doesn't move in step
     * @param sway   strength of the idle sway (1 = default, 0 = still)
     * @param stir   0..1, how close a player is
     * @param strain 0..1, how hard the post reaches for a flier
     * @param tx     the point the chains lean toward (player, block-relative); ignored when stir and strain are 0
     */
    public static void pose(float time, float phase, float sway, float stir, float strain, float tx, float ty, float tz, float[][][] out) {
        float speed = 1F + 0.8F * stir + 1.5F * strain;
        float w1 = (float) (2 * Math.PI / 5.3) * speed, w2 = (float) (2 * Math.PI / 3.7) * speed;
        float amp = (float) Math.toRadians(sway * (4F + 2.5F * stir) * (1F - 0.6F * strain));
        float shiver = (float) Math.toRadians(1.6F * strain);
        float rest = 1F - 0.35F * stir - 0.4F * strain;
        for (int c = 0; c < CHAINS; c++) {
            float sx = (c & 1) == 0 ? -1 : 1, sz = (c & 2) == 0 ? -1 : 1;
            float inv = (float) (1 / Math.sqrt(2));
            float rx = sx * inv, rz = sz * inv;   // outward, along the diagonal
            float qx = -rz, qz = rx;              // across it
            float cp = phase + c * 1.7F;
            float px = 0.5F + sx * BASE_OFFSET, py = BASE_Y, pz = 0.5F + sz * BASE_OFFSET;
            out[c][0][0] = px;
            out[c][0][1] = py;
            out[c][0][2] = pz;
            for (int i = 0; i < SEGMENTS; i++) {
                float k = i / (float) (SEGMENTS - 1);
                float pitch = (float) Math.toRadians((PITCH0 + i * PITCH_STEP) * rest)
                        + amp * (0.4F + 0.6F * k) * (float) Math.sin(w1 * time + cp - 0.55F * i)
                        + shiver * (float) Math.sin(19F * time + cp * 3 + i);
                float yaw = amp * 1.2F * (0.3F + 0.7F * k) * (float) Math.sin(w2 * time + cp * 1.3F - 0.5F * i)
                        + shiver * (float) Math.cos(23F * time + cp * 2 + i);
                float sp = (float) Math.sin(pitch), cpch = (float) Math.cos(pitch), sy = (float) Math.sin(yaw), cy = (float) Math.cos(yaw);
                float dx = rx * sp * cy + qx * sy, dy = cpch * cy, dz = rz * sp * cy + qz * sy;
                float pull = (0.12F * stir + 0.7F * strain) * (i + 1) / SEGMENTS;
                if (pull > 0) {
                    float gx = tx - px, gy = ty - py, gz = tz - pz;
                    float gl = (float) Math.sqrt(gx * gx + gy * gy + gz * gz);
                    if (gl > 1e-4F) {
                        dx += (gx / gl - dx) * pull;
                        dy += (gy / gl - dy) * pull;
                        dz += (gz / gl - dz) * pull;
                    }
                }
                float dl = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dl < 0.2F) {
                    // The pull points nearly against the chain (a flier below): keep the unpulled direction rather than
                    // let the blend collapse the segment and flip it.
                    dx = rx * sp * cy + qx * sy;
                    dy = cpch * cy;
                    dz = rz * sp * cy + qz * sy;
                    dl = 1F;
                }
                px += dx / dl * SEGMENT;
                py += dy / dl * SEGMENT;
                pz += dz / dl * SEGMENT;
                out[c][i + 1][0] = px;
                out[c][i + 1][1] = py;
                out[c][i + 1][2] = pz;
            }
        }
    }

    /**
     * How lit a point {@code joint} (0..SEGMENTS, fractional) along {@code chain} is, 0..1: a pulse climbs each chain
     * every few seconds, quicker when stirred; straining lights every link.
     */
    public static float glow(float time, float phase, int chain, float joint, float stir, float strain) {
        float period = 3.6F / (1F + stir);
        float x = time / period + phase / (float) (2 * Math.PI) + chain * 0.29F;
        x -= (float) Math.floor(x);
        float s = x * (SEGMENTS + 4) - 1.5F;
        float b = Math.max(0F, 1F - Math.abs(joint - s) / 1.3F);
        return Math.max(b, Math.min(1F, strain));
    }

    /** The heart crystal's brightness, 0.55..1: a slow double beat, quicker when stirred or straining. */
    public static float heart(float time, float phase, float stir, float strain) {
        float x = time / (2.4F / (1F + 0.6F * stir + 1.2F * strain)) + phase / (float) (2 * Math.PI);
        x -= (float) Math.floor(x);
        float a = bump(x, 0F), b = 0.7F * bump(x, 0.18F);
        return 0.55F + 0.45F * Math.max(a, b);
    }

    private static float bump(float x, float at) {
        float d = Math.abs(x - at);
        d = Math.min(d, 1F - d);
        float z = d / 0.06F;
        return (float) Math.exp(-z * z);
    }

    /** A stable per-post phase (radians) from its block position. */
    public static float phaseOf(int x, int y, int z) {
        long h = x * 3129871L ^ z * 116129781L ^ y * 42317861L;
        h = h * h * 42317861L + h * 11L;
        return ((h >> 16) & 0xFFFF) / 65536F * (float) (2 * Math.PI);
    }
}
