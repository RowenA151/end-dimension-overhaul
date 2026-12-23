package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The breath a Wyrm draws in before its dive glows in its open jaws, brightest at the throat. Sizes are the model's (geo/wyrm.geo.json). */
final class MawLight extends GeoRenderLayer<Wyrm> {
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    private static final float THROAT = -21.4F / 16, TIP = -30.4F / 16, HALF = 2.0F / 16, ROOF = 8.65F / 16, FLOOR = 9.05F / 16, HINGE_Y = 9.1F / 16, HINGE_Z = -20.4F / 16;

    MawLight(GeoRenderer<Wyrm> renderer) {
        super(renderer);
    }

    /** Where the head was drawn this time, and how far the jaw hangs open. */
    private PoseStack.Pose head;
    private float open;

    @Override
    public void renderForBone(PoseStack pose, Wyrm wyrm, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            float partialTick, int light, int overlay) {
        if (!bone.getName().equals("head")) return;
        head = pose.last().copy();
        for (GeoBone b : bone.getChildBones()) if (b.getName().equals("jaw")) open = b.getRotX();
    }

    /** After every bone: the glow leaves no depth, so a jaw drawn later would cover it. */
    @Override
    public void render(PoseStack pose, Wyrm wyrm, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            float partialTick, int light, int overlay) {
        PoseStack.Pose p = head;
        head = null; // one layer draws every Wyrm
        float k = LitWithin.lit(wyrm, wyrm.isRearing(), partialTick);
        if (p == null || k <= 0 || wyrm.isInvisible()) return;
        // it fills the wedge between the roof of the mouth and the jaw, which turns about its hinge
        float cos = Mth.cos(open), sin = Mth.sin(open), down = FLOOR - HINGE_Y, out = TIP - HINGE_Z;
        float tipY = HINGE_Y + down * cos - out * sin, tipZ = HINGE_Z + down * sin + out * cos;
        boolean waits = WaitingLight.waits();
        if (waits && DeckMesh.shadowPass()) return;
        VertexConsumer glow = waits ? null : buffers.getBuffer(GLOW);
        for (float x : new float[] {-HALF, HALF}) {
            face(glow, p, k, x, ROOF, THROAT, x, ROOF, TIP, x, tipY, tipZ, x, FLOOR, THROAT);
        }
        face(glow, p, k, -HALF, ROOF, THROAT, -HALF, ROOF, TIP, HALF, ROOF, TIP, HALF, ROOF, THROAT);
        face(glow, p, k, -HALF, FLOOR, THROAT, -HALF, tipY, tipZ, HALF, tipY, tipZ, HALF, FLOOR, THROAT);
    }

    /** A face from the throat (corners 1 and 4) to the tip (2 and 3), seen from both sides; without {@code out} it waits. */
    private static void face(@javax.annotation.Nullable VertexConsumer out, PoseStack.Pose p, float k, float... c) {
        for (int i : new int[] {0, 1, 2, 3, 3, 2, 1, 0}) {
            float s = i == 1 || i == 2 ? 0 : k * 0.8F;
            if (out == null) {
                WaitingLight.add(p.pose().transformPosition(c[i * 3], c[i * 3 + 1], c[i * 3 + 2], new Vector3f()), 0.35F * s, 0.95F * s, s);
                continue;
            }
            out.addVertex(p, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(PackGlow.fade(0.35F * s), PackGlow.fade(0.95F * s), PackGlow.fade(s), 1).setUv(0.5F, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        }
    }
}
