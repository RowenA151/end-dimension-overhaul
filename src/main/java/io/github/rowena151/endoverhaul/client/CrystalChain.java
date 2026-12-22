package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * The void crystal's chain to the dragon it heals (gallery finding 22: vanilla's beam read as black speckle): solid
 * full-bright pale-cyan links in two crossed planes, running from the crystal into the dragon, with a soft cyan light
 * round them. Width, speed and light are {@code look.tether.*}.
 */
final class CrystalChain {
    private CrystalChain() {}

    private static final ResourceLocation LINKS = EndOverhaul.id("textures/effect/crystal_chain.png"), GLOW = EndOverhaul.id("textures/effect/crystal_chain_glow.png");
    /** A link's length for its width (texture: 8 wide, 16 long). */
    private static final float ASPECT = 2F;
    /** Longest quad, blocks: short ones keep the texture steady and the fog right along a long chain. */
    private static final double PIECE = 4;

    /** Draws it from the dragon (the pose's origin, {@code scale} its size) to {@code to}, the crystal, relative to it. */
    static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 to, float scale, float ticks) {
        Vec3 from = new Vec3(0, 2.0 * scale, 0), d = to.subtract(from);
        double len = d.length();
        if (len < 0.1) return;
        Vec3 dir = d.scale(1 / len);
        float half = LookConfig.TETHER_WIDTH.f() / 2, two = LookConfig.TETHER_WIDTH.f() * ASPECT * 2; // the texture holds two links
        Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 a = dir.cross(up).normalize(), b = dir.cross(a).normalize();
        // turned an eighth, so neither plane is edge-on from the ground
        Vec3 w1 = a.add(b).normalize(), w2 = a.subtract(b).normalize();
        // v grows toward the crystal and with time, so the links run into the dragon
        float run = (float) (ticks / 20.0 * LookConfig.TETHER_SPEED.get() / two % 1.0);
        PoseStack.Pose p = pose.last();
        float glow = LookConfig.TETHER_GLOW.f();
        if (glow > 0.01F) {
            float beat = glow * (0.85F + 0.15F * (float) Math.sin(ticks * 0.15F));
            // a ribbon turned to the camera: the pose's origin is the dragon, relative to the camera
            var o = p.pose().getTranslation(new org.joml.Vector3f());
            Vec3 side = new Vec3(o.x, o.y, o.z).add(from).cross(dir);
            side = side.lengthSqr() > 1e-4 ? side.normalize() : w1;
            VertexConsumer g = buffers.getBuffer(RenderType.eyes(GLOW));
            plane(g, p, from, dir, len, side, half * 3.2F, 0, 1, two, 0, beat);
        }
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(LINKS));
        plane(c, p, from, dir, len, w1, half, 0, 0.5F, two, run, 1);
        plane(c, p, from, dir, len, w2, half, 0.5F, 1, two, run, 1);
    }

    private static void plane(VertexConsumer c, PoseStack.Pose p, Vec3 from, Vec3 dir, double len, Vec3 w, float half, float u0, float u1, float two, float run, float k) {
        for (double s = 0; s < len; s += PIECE) {
            double e = Math.min(len, s + PIECE);
            Vec3 a = from.add(dir.scale(s)), b = from.add(dir.scale(e));
            // each piece starts at its own whole turn of the texture: large v would swim
            float v0 = (float) (s / two % 1.0) + run, v1 = v0 + (float) ((e - s) / two);
            vertex(c, p, a, w, -half, u0, v0, k);
            vertex(c, p, a, w, half, u1, v0, k);
            vertex(c, p, b, w, half, u1, v1, k);
            vertex(c, p, b, w, -half, u0, v1, k);
        }
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose p, Vec3 at, Vec3 w, float side, float u, float v, float k) {
        c.addVertex(p, (float) (at.x + w.x * side), (float) (at.y + w.y * side), (float) (at.z + w.z * side)).setColor(k, k, k, 1F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0F, 1F, 0F);
    }
}
