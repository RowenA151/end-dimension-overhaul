package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A particle that draws a whole shape over the land under it, full-bright and seen from both sides ({@link BreathBand},
 * {@link TelegraphMark}). It reads only the client's own blocks, each column once.
 */
abstract class GroundDraw extends Particle {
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
            return "ENDOVERHAUL_GROUND_DRAW";
        }
    };
    static final float[] CYAN = {0x3F / 255F, 0xE6 / 255F, 0xD2 / 255F}, PALE = {0xC8 / 255F, 0xFF / 255F, 0xF6 / 255F},
            NAVY = {0x0E / 255F, 0x2A / 255F, 0x3A / 255F}, WHITE = {1, 1, 1}, BED = {0x0C / 255F, 0x6C / 255F, 0x74 / 255F};
    /** Blocks over and under the expected height a column's top is looked for. */
    private static final int UP = 4, DOWN = 7;

    private final Long2FloatOpenHashMap tops = new Long2FloatOpenHashMap();

    GroundDraw(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        tops.defaultReturnValue(Float.NaN);
        hasPhysics = false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return TYPE;
    }

    /** A quad seen from both sides: corners (u0 v1), (u0 v0), (u1 v0), (u1 v1), the sprite turned {@code turn} quarters. */
    static void quad(VertexConsumer b, TextureAtlasSprite s, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2,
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

    /** A level quad seen from above only: half the work of {@link #quad}, for the many pieces that lie on the ground. */
    static void floor(VertexConsumer b, TextureAtlasSprite s, double x0, double z0, double x1, double z1, double x2, double z2, double x3, double z3, double h,
            float[] c, float alpha) {
        float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV1();
        vert(b, x3, h, z3, u1, v1, c, alpha);
        vert(b, x2, h, z2, u1, v0, c, alpha);
        vert(b, x1, h, z1, u0, v0, c, alpha);
        vert(b, x0, h, z0, u0, v1, c, alpha);
    }

    private static void vert(VertexConsumer b, double x, double y, double z, float u, float v, float[] c, float a) {
        b.addVertex((float) x, (float) y, (float) z).setUv(u, v).setColor(c[0], c[1], c[2], Mth.clamp(a, 0, 1)).setLight(LightTexture.FULL_BRIGHT);
    }

    /** The height the ground at (x, z) should be near: the start's, unless the shape itself climbs. */
    double expected(double px, double pz) {
        return y;
    }

    /** The shape moved to other ground: columns are looked up anew. */
    void forgetGround() {
        tops.clear();
    }

    /** The top of the ground in the column at (x, z), near its {@link #expected} height; that height itself over the void or in a wall. */
    double top(double px, double pz) {
        int bx = Mth.floor(px), bz = Mth.floor(pz);
        long key = (long) bx << 32 | bz & 0xFFFFFFFFL;
        float h = tops.get(key);
        if (Float.isNaN(h)) {
            double near = expected(px, pz);
            h = (float) near;
            var m = new BlockPos.MutableBlockPos();
            int from = Mth.floor(near) + UP;
            for (int by = from; by >= Mth.floor(near) - DOWN; by--) {
                var shape = level.getBlockState(m.set(bx, by, bz)).getCollisionShape(level, m);
                if (shape.isEmpty()) continue;
                if (by < from) h = (float) (by + shape.max(Direction.Axis.Y));
                break;
            }
            tops.put(key, h);
        }
        return h;
    }
}
