package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.block.DragonHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.HeartHollows;
import io.github.rowena151.endoverhaul.under.HeartveinBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * The Dragon Heart as a light (gallery finding 4, Dec 21: in its own hollow it was the darkest thing in the room). Set
 * down anywhere it wears a soft halo over its block. In a cradle it is a great cut crystal, white-cyan at its middle,
 * held by strands of light from the basket's four ribs, with slow rays round it, all swelling on each beat.
 */
public final class DragonHeartRenderer implements BlockEntityRenderer<DragonHeartBlockEntity> {
    private static final int WHITE = 0xF4FFFD, PALE = 0xC8FFF6, CYAN = 0x3FE6D2, DEEP = 0x1FA6A8, VIOLET = 0x9C7BFF;
    private static final int SIDES = 8;

    private final BlockEntityRendererProvider.Context ctx;

    public DragonHeartRenderer(BlockEntityRendererProvider.Context ctx) {
        this.ctx = ctx;
    }

    @Override
    public void render(DragonHeartBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        long tick = level.getGameTime();
        look(be, level, tick);
        float now = (tick % 480_000L) + partial;
        // the beat: a quick swell that dies away, a second softer one after it; between them it breathes
        float since = be.beatAt == Long.MIN_VALUE ? 1000 : tick - be.beatAt + partial;
        float beat = swell(since) + 0.55F * swell(since - 7), breath = 0.5F + 0.5F * Mth.sin(now * 0.06F);
        float glow = (float) UnderConfig.heartGlow();
        Quaternionf camera = ctx.getBlockEntityRenderDispatcher().camera.rotation();
        pose.pushPose();
        if (!be.cradled) {
            pose.translate(0.5, 0.32, 0.5);
            pose.mulPose(camera);
            VertexConsumer c = buffers.getBuffer(RenderType.lightning());
            disc(c, pose.last().pose(), 1.15F + 0.1F * breath, 0, CYAN, 0.30F * glow * (0.85F + 0.15F * breath));
            pose.popPose();
            return;
        }
        float size = (float) UnderConfig.heartSize() * (1 + 0.03F * breath + 0.16F * beat);
        pose.translate(0.5, 0.2 + size * 0.75, 0.5);
        // the crystal: a cut stone turning slowly, an outer shell turning against it
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(now * 0.012F));
        stone(buffers.getBuffer(RenderType.debugQuads()), pose.last().pose(), size * 0.80F, size * 1.18F, 1F, beat);
        pose.popPose();
        VertexConsumer c = buffers.getBuffer(RenderType.lightning());
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(-now * 0.02F));
        shell(c, pose.last().pose(), size, size * 1.42F, (0.16F + 0.25F * beat) * glow);
        pose.popPose();
        strands(c, pose.last().pose(), size, now, (0.55F + 0.45F * beat) * glow);
        pose.mulPose(camera);
        Matrix4f m = pose.last().pose();
        disc(c, m, 3.4F + 1.2F * beat, 0, CYAN, (0.34F + 0.22F * beat) * glow);
        disc(c, m, size * 1.7F, 0, PALE, (0.45F + 0.3F * beat) * glow);
        rays(c, m, 2.6F + 1.6F * beat, now, (0.16F + 0.22F * beat) * glow);
        pose.popPose();
    }

    private static float swell(float t) {
        return t < 0 ? 0 : t < 3 ? t / 3 : (float) Math.exp(-(t - 3) / 6);
    }

    /** Whether the Heart is cradled (looked at twice a second), and when its plate last lit for a beat. */
    private static void look(DragonHeartBlockEntity be, Level level, long tick) {
        if (tick == be.lookedAt) return;
        BlockPos pos = be.getBlockPos();
        if (be.lookedAt == Long.MIN_VALUE || tick % 10 == 0 || tick < be.lookedAt) be.cradled = HeartHollows.cradled(level, pos);
        be.lookedAt = tick;
        var under = level.getBlockState(pos.below());
        boolean beating = be.cradled && under.is(ModUnder.HEARTVEIN.get()) && under.getValue(HeartveinBlock.BEAT);
        if (beating && !be.beating) be.beatAt = tick;
        be.beating = beating;
    }

    /** A cut stone: a point, two rings of facets and a longer point under them; each facet its own shade. */
    private static void stone(VertexConsumer c, Matrix4f m, float r, float h, float alpha, float beat) {
        float[] ys = {h, h * 0.42F, -h * 0.18F, -h * 1.05F}, rs = {0, r * 0.86F, r, 0};
        for (int ring = 0; ring < 3; ring++)
            for (int i = 0; i < SIDES; i++) {
                float a = i * Mth.TWO_PI / SIDES, b = (i + 1) * Mth.TWO_PI / SIDES;
                int k = (i * 5 + ring * 3) % 8;
                int face = k == 0 ? VIOLET : k <= 2 ? DEEP : k <= 4 ? CYAN : k <= 6 ? PALE : WHITE;
                int up = blend(face, WHITE, ring == 0 ? 0.35F + 0.4F * beat : 0.55F + 0.35F * beat), low = blend(face, ring == 2 ? CYAN : WHITE, 0.25F + 0.5F * beat);
                v(c, m, Mth.cos(a) * rs[ring], ys[ring], Mth.sin(a) * rs[ring], up, alpha);
                v(c, m, Mth.cos(b) * rs[ring], ys[ring], Mth.sin(b) * rs[ring], up, alpha);
                v(c, m, Mth.cos(b) * rs[ring + 1], ys[ring + 1], Mth.sin(b) * rs[ring + 1], low, alpha);
                v(c, m, Mth.cos(a) * rs[ring + 1], ys[ring + 1], Mth.sin(a) * rs[ring + 1], low, alpha);
            }
    }

    /** The glass round it: violet at its waist, clear at its points. */
    private static void shell(VertexConsumer c, Matrix4f m, float r, float h, float a) {
        for (int i = 0; i < 6; i++) {
            float p = i * Mth.TWO_PI / 6, q = (i + 1) * Mth.TWO_PI / 6;
            for (int s = -1; s <= 1; s += 2) {
                both(c, m, Mth.cos(p) * r, 0, Mth.sin(p) * r, Mth.cos(q) * r, 0, Mth.sin(q) * r, 0, s * h, 0, 0, s * h, 0, VIOLET, a, CYAN, 0);
            }
        }
    }

    /** Strands of light from the basket's corner ribs, sagging into the stone. */
    private static void strands(VertexConsumer c, Matrix4f m, float size, float now, float a) {
        for (int k = 0; k < 8; k++) {
            float sx = (k & 1) == 0 ? -1 : 1, sz = (k & 2) == 0 ? -1 : 1, from = (k & 4) == 0 ? 1.35F : -1.2F;
            float px = 0, py = 0, pz = 0;
            for (int i = 0; i <= 10; i++) {
                float f = i / 10F, g = 1 - f;
                float x = sx * (1.55F * g + size * 0.45F * f), z = sz * (1.55F * g + size * 0.45F * f);
                float y = from * g * g + 0.10F * Mth.sin(now * 0.11F + k * 1.7F + f * 5) * f * g * 4;
                if (i > 0) {
                    float w = 0.05F;
                    both(c, m, px, py - w, pz, x, y - w, z, x, y + w, z, px, py + w, pz, PALE, a * (0.35F + 0.65F * f), CYAN, a * (0.35F + 0.65F * f));
                    both(c, m, px - w * sx, py, pz + w * sz, x - w * sx, y, z + w * sz, x + w * sx, y, z - w * sz, px + w * sx, py, pz - w * sz, CYAN, a * (0.35F + 0.65F * f), PALE, a * (0.35F + 0.65F * f));
                }
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    /** A round glow facing the camera, bright at its middle. */
    private static void disc(VertexConsumer c, Matrix4f m, float r, float z, int rgb, float a) {
        int n = 24;
        for (int band = 0; band < 3; band++) { // three bands, so it falls off softly
            float r0 = r * band / 3F, r1 = r * (band + 1) / 3F, a0 = a * (float) Math.pow(1 - band / 3F, 2), a1 = a * (float) Math.pow(1 - (band + 1) / 3F, 2);
            for (int i = 0; i < n; i++) {
                float p = i * Mth.TWO_PI / n, q = (i + 1) * Mth.TWO_PI / n;
                both(c, m, Mth.cos(p) * r0, Mth.sin(p) * r0, z, Mth.cos(q) * r0, Mth.sin(q) * r0, z, Mth.cos(q) * r1, Mth.sin(q) * r1, z, Mth.cos(p) * r1, Mth.sin(p) * r1, z, rgb, a0, rgb, a1);
            }
        }
    }

    private static void rays(VertexConsumer c, Matrix4f m, float r, float now, float a) {
        for (int i = 0; i < 9; i++) {
            float t = i * Mth.TWO_PI / 9 + now * (i % 2 == 0 ? 0.004F : -0.003F), w = 0.07F + 0.03F * (i % 3), len = r * (0.7F + 0.3F * Mth.sin(now * 0.03F + i * 2));
            both(c, m, 0, 0, 0, 0, 0, 0, Mth.cos(t + w) * len, Mth.sin(t + w) * len, 0, Mth.cos(t - w) * len, Mth.sin(t - w) * len, 0, PALE, a, CYAN, 0);
        }
    }

    private static int blend(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), l = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    private static void v(VertexConsumer c, Matrix4f m, float x, float y, float z, int rgb, float a) {
        c.addVertex(m, x, y, z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255));
    }

    /** A quad seen from both sides: its first two corners one colour, its last two another. */
    private static void both(VertexConsumer c, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
            int in, float a0, int out, float a1) {
        v(c, m, x0, y0, z0, in, a0);
        v(c, m, x1, y1, z1, in, a0);
        v(c, m, x2, y2, z2, out, a1);
        v(c, m, x3, y3, z3, out, a1);
        v(c, m, x3, y3, z3, out, a1);
        v(c, m, x2, y2, z2, out, a1);
        v(c, m, x1, y1, z1, in, a0);
        v(c, m, x0, y0, z0, in, a0);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(DragonHeartBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(5);
    }
}
