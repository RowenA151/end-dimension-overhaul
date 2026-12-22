package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.dragon.BreathBandParticle;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Spiral Breath on the ground (gallery finding 9): each arm a solid abyss-cyan band with a navy rim that lies on the land
 * under it step by step, and a low curtain of breath standing on its two edges so it reads at eye level too. While it
 * warns, big pale arrows beside each arm march the way it will turn; then the bands burn bright and sweep. Full-bright,
 * from {@code particle/breath_band_*.png} (scripts/look-textures.py). Reads only the client's own blocks, each column once.
 */
final class BreathBand extends Particle {
    /** As vanilla's translucent sheet but without writing depth: a see-through curtain must not cut out what is behind it. */
    private static final ParticleRenderType TYPE = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "ENDOVERHAUL_BREATH_BAND";
        }
    };
    private static final float[] CYAN = {0x3F / 255F, 0xE6 / 255F, 0xD2 / 255F}, PALE = {0xC8 / 255F, 0xFF / 255F, 0xF6 / 255F},
            NAVY = {0x0E / 255F, 0x2A / 255F, 0x3A / 255F}, WHITE = {1, 1, 1}, BED = {0x0C / 255F, 0x6C / 255F, 0x74 / 255F};
    private static final int FADE = 6;
    /** Blocks over and under the centre's ground a column's top is looked for. */
    private static final int UP = 4, DOWN = 7;

    private final BreathBandParticle o;
    private final TextureAtlasSprite fill, curtain, arrow, solid;
    private final Long2FloatOpenHashMap tops = new Long2FloatOpenHashMap();
    /** The tick it began to fade at (its dragon stopped, or its time was up). */
    private int fadeFrom = Integer.MAX_VALUE;

    BreathBand(ClientLevel level, double x, double y, double z, BreathBandParticle o, SpriteSet sprites) {
        super(level, x, y, z);
        this.o = o;
        fill = sprites.get(0, 3);
        curtain = sprites.get(1, 3);
        arrow = sprites.get(2, 3);
        solid = sprites.get(3, 3);
        tops.defaultReturnValue(Float.NaN);
        lifetime = o.warn() + o.burn() + FADE;
        hasPhysics = false;
    }

    @Override
    public void tick() {
        if (age++ >= lifetime || age > (long) fadeFrom + FADE) {
            remove();
            return;
        }
        if (fadeFrom != Integer.MAX_VALUE) return;
        // its pose is synced a tick or so after the band is sent: only then does "no pose" mean the attack is over
        var d = level.getEntity(o.dragon());
        boolean gone = o.dragon() >= 0 && age > 10 && (!(d instanceof ClusterDragon c) || !c.attacking());
        if (gone || age >= o.warn() + o.burn()) fadeFrom = age;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return TYPE;
    }

    @Override
    public AABB getRenderBoundingBox(float partial) {
        return new AABB(x, y, z, x, y, z).inflate(o.reach() + 6, 12, o.reach() + 6);
    }

    @Override
    public void render(VertexConsumer b, Camera camera, float partial) {
        var cam = camera.getPosition();
        float t = age + partial;
        boolean burning = t >= o.warn();
        float show = Mth.clamp(t / 6F, 0, 1);
        if (fadeFrom != Integer.MAX_VALUE) show *= Mth.clamp(1 - (t - fadeFrom) / FADE, 0, 1);
        float turned = burning ? o.turn() * (Math.min(t, o.warn() + o.burn()) - o.warn()) : 0;
        // the warning breathes, faster as it runs out; the burn is steady
        float left = Mth.clamp(1 - t / Math.max(1, o.warn()), 0, 1);
        float pulse = burning ? 1 : 0.8F + 0.2F * Mth.sin(t * (0.35F + 0.5F * (1 - left)));
        float body = show * pulse * (burning ? LookConfig.BAND_BURN.f() : LookConfig.BAND_WARN.f());
        float high = LookConfig.BAND_EDGE.f() * (burning ? 1.6F : 1F);
        for (int i = 0; i < o.arms(); i++) {
            double a = Math.toRadians(o.angle() + turned + 360.0 * i / o.arms());
            arm(b, cam.x, cam.y, cam.z, a, body, show, high, burning, t);
        }
        if (!burning && o.turn() != 0) arrows(b, cam.x, cam.y, cam.z, show, t);
    }

    private void arm(VertexConsumer b, double cx, double cy, double cz, double a, float body, float show, float high, boolean burning, float t) {
        double fx = -Math.sin(a), fz = Math.cos(a), sx = -fz, sz = fx, half = o.width() / 2.0;
        float[] in = burning ? PALE : CYAN;
        int n = Math.max(1, Math.round(o.reach() - o.clear()));
        double step = (o.reach() - o.clear()) / n;
        double rim = Math.min(0.22, half / 4), line = Math.min(0.22, half / 4);
        // the breath runs out along the lane, a texel at a time
        for (int k = 0; k < n; k++) {
            double r0 = o.clear() + k * step, r1 = r0 + step;
            // a deep teal bed under the breath: cyan alone washes out on pale End Stone
            strip(b, solid, cx, cy, cz, fx, fz, sx, sz, r0, r1, -half, half, 0.04, BED, body * (burning ? 0.85F : 0.7F), 0);
            int parts = Math.max(2, (int) Math.ceil(o.width()));
            for (int p = 0; p < parts; p++) {
                double w0 = -half + o.width() * p / parts, w1 = -half + o.width() * (p + 1) / parts;
                strip(b, fill, cx, cy, cz, fx, fz, sx, sz, r0, r1, w0, w1, 0.06, CYAN, body, (k + p * 3) & 3);
            }
            for (int side = -1; side <= 1; side += 2) {
                // the rim: navy outside, bright inside, so it shows on pale End Stone and on black obsidian alike
                double w = side * half;
                strip(b, solid, cx, cy, cz, fx, fz, sx, sz, r0, r1, Math.min(w, w + side * rim), Math.max(w, w + side * rim), 0.07, NAVY, show, 0);
                strip(b, solid, cx, cy, cz, fx, fz, sx, sz, r0, r1, Math.min(w, w - side * line), Math.max(w, w - side * line), 0.07, in, show, 0);
                wall(b, cx, cy, cz, x + fx * r0 + sx * w, z + fz * r0 + sz * w, x + fx * r1 + sx * w, z + fz * r1 + sz * w, high, in, show * (burning ? 1F : 0.85F), k, t);
            }
        }
        // the ends of the lane closed
        for (double r : new double[] {o.clear(), o.reach()}) {
            double d = r == o.clear() ? -rim : rim;
            strip(b, solid, cx, cy, cz, fx, fz, sx, sz, Math.min(r, r + d), Math.max(r, r + d), -half - rim, half + rim, 0.07, NAVY, show, 0);
        }
    }

    /** A flat piece of lane between r0..r1 out and w0..w1 across, on the highest ground under its corners. */
    private void strip(VertexConsumer b, TextureAtlasSprite s, double cx, double cy, double cz, double fx, double fz, double sx, double sz, double r0, double r1,
            double w0, double w1, double lift, float[] c, float alpha, int turn) {
        double x0 = x + fx * r0 + sx * w0, z0 = z + fz * r0 + sz * w0, x1 = x + fx * r1 + sx * w0, z1 = z + fz * r1 + sz * w0;
        double x2 = x + fx * r1 + sx * w1, z2 = z + fz * r1 + sz * w1, x3 = x + fx * r0 + sx * w1, z3 = z + fz * r0 + sz * w1;
        double h = Math.max(Math.max(top(x0, z0), top(x1, z1)), Math.max(top(x2, z2), top(x3, z3))) + lift;
        quad(b, s, x0 - cx, h - cy, z0 - cz, x1 - cx, h - cy, z1 - cz, x2 - cx, h - cy, z2 - cz, x3 - cx, h - cy, z3 - cz, c, alpha, alpha, turn);
    }

    /** The curtain standing on a lane's edge, fading out upward. */
    private void wall(VertexConsumer b, double cx, double cy, double cz, double x0, double z0, double x1, double z1, float high, float[] c, float alpha, int k, float t) {
        if (high <= 0.01F) return;
        double h = Math.max(top(x0, z0), top(x1, z1)) + 0.05;
        float up = high * (0.85F + 0.15F * Mth.sin(k * 1.7F + t * 0.25F));
        // bottom corners first: the curtain's sprite is clear at its top
        quad(b, curtain, x0 - cx, h - cy, z0 - cz, x0 - cx, h + up - cy, z0 - cz, x1 - cx, h + up - cy, z1 - cz, x1 - cx, h - cy, z1 - cz, c, alpha, alpha, 0);
    }

    /** Big arrows beside each arm, one after another ahead of it, marching the way it will turn. */
    private void arrows(VertexConsumer b, double cx, double cy, double cz, float show, float t) {
        float size = LookConfig.BAND_ARROW.f();
        if (size <= 0.01F) return;
        double way = Math.signum(o.turn());
        double[] at = {o.clear() + (o.reach() - o.clear()) * 0.42, o.clear() + (o.reach() - o.clear()) * 0.86};
        for (int i = 0; i < o.arms(); i++)
            for (double r : at)
                for (int k = 0; k < 3; k++) {
                    double off = o.width() / 2.0 + size * (0.75 + k * 0.95);
                    double a = Math.toRadians(o.angle() + 360.0 * i / o.arms() + way * Math.toDegrees(off / r));
                    // each lights up in turn
                    float lit = 0.45F + 0.55F * Math.max(0, Mth.cos((t * 0.12F - k / 3F) * Mth.TWO_PI));
                    double ax = x - Math.sin(a) * r, az = z + Math.cos(a) * r;
                    double fx = -Math.cos(a) * way, fz = -Math.sin(a) * way; // along the turn
                    double sx = -fz, sz = fx, h = size / 2;
                    double x0 = ax - fx * h - sx * h, z0 = az - fz * h - sz * h, x1 = ax + fx * h - sx * h, z1 = az + fz * h - sz * h;
                    double x2 = ax + fx * h + sx * h, z2 = az + fz * h + sz * h, x3 = ax - fx * h + sx * h, z3 = az - fz * h + sz * h;
                    double y = Math.max(top(ax, az), Math.max(Math.max(top(x0, z0), top(x1, z1)), Math.max(top(x2, z2), top(x3, z3)))) + 0.09;
                    quad(b, arrow, x0 - cx, y - cy, z0 - cz, x1 - cx, y - cy, z1 - cz, x2 - cx, y - cy, z2 - cz, x3 - cx, y - cy, z3 - cz, WHITE, show * lit, show * lit, 0);
                }
    }

    /** A quad seen from both sides: corners (u0 v1), (u0 v0), (u1 v0), (u1 v1), the sprite turned {@code turn} quarters. */
    private static void quad(VertexConsumer b, TextureAtlasSprite s, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2,
            double x3, double y3, double z3, float[] c, float a0, float a1, int turn) {
        float[] us = {s.getU0(), s.getU0(), s.getU1(), s.getU1()}, vs = {s.getV1(), s.getV0(), s.getV0(), s.getV1()};
        int q = turn & 3;
        vert(b, x0, y0, z0, us[q], vs[q], c, a0);
        vert(b, x1, y1, z1, us[q + 1 & 3], vs[q + 1 & 3], c, a1);
        vert(b, x2, y2, z2, us[q + 2 & 3], vs[q + 2 & 3], c, a1);
        vert(b, x3, y3, z3, us[q + 3 & 3], vs[q + 3 & 3], c, a0);
        vert(b, x3, y3, z3, us[q + 3 & 3], vs[q + 3 & 3], c, a0);
        vert(b, x2, y2, z2, us[q + 2 & 3], vs[q + 2 & 3], c, a1);
        vert(b, x1, y1, z1, us[q + 1 & 3], vs[q + 1 & 3], c, a1);
        vert(b, x0, y0, z0, us[q], vs[q], c, a0);
    }

    private static void vert(VertexConsumer b, double x, double y, double z, float u, float v, float[] c, float a) {
        b.addVertex((float) x, (float) y, (float) z).setUv(u, v).setColor(c[0], c[1], c[2], Mth.clamp(a, 0, 1)).setLight(LightTexture.FULL_BRIGHT);
    }

    /** The top of the ground in the column at (x, z), near the centre's height; the centre's own height over the void or in a wall. */
    private double top(double px, double pz) {
        int bx = Mth.floor(px), bz = Mth.floor(pz);
        long key = (long) bx << 32 | bz & 0xFFFFFFFFL;
        float h = tops.get(key);
        if (Float.isNaN(h)) {
            h = (float) y;
            var m = new BlockPos.MutableBlockPos();
            int from = Mth.floor(y) + UP;
            for (int by = from; by >= Mth.floor(y) - DOWN; by--) {
                var shape = level.getBlockState(m.set(bx, by, bz)).getCollisionShape(level, m);
                if (shape.isEmpty()) continue;
                if (by < from) h = (float) (by + shape.max(net.minecraft.core.Direction.Axis.Y));
                break;
            }
            tops.put(key, h);
        }
        return h;
    }
}
