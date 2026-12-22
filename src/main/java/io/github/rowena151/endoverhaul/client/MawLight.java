package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The breath a Wyrm draws in before its dive glows in its open jaws, brightest at the throat. Sizes are the model's (geo/wyrm.geo.json). */
final class MawLight extends GeoRenderLayer<Wyrm> {
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    private static final float THROAT = -21.4F / 16, TIP = -30.4F / 16, HALF = 2.0F / 16, ROOF = 8.65F / 16, FLOOR = 9.05F / 16, HINGE_Y = 9.1F / 16, HINGE_Z = -20.4F / 16;

    /** A corner of light, from the eye. */
    private record Corner(Vector3f at, float r, float g, float b) {}

    /** The light of this frame that waits for the shader pack to finish: a pack paints its sky over light that hangs in the open air. */
    private static final List<Corner> WAITING = new ArrayList<>();
    static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) WAITING.clear();
        });
        PackPass.replay(MawLight::drawWaiting);
    }

    private static void drawWaiting(RenderLevelStageEvent e) {
        if (WAITING.isEmpty() || !PackPass.afterPack()) return;
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        for (Corner c : WAITING) {
            // light is added, so it fades to black in the fog, as vanilla's does
            float t = Mth.clamp((c.at().length() - start) / Math.max(0.01F, end - start), 0, 1), left = 1 - t * t * (3 - 2 * t);
            out.addVertex(c.at().x, c.at().y, c.at().z).setColor(c.r() * left, c.g() * left, c.b() * left, 1);
        }
        WAITING.clear();
        MeshData mesh = out.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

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
        boolean waits = PackGlow.world() && PackPass.packToCome();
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
                WAITING.add(new Corner(p.pose().transformPosition(c[i * 3], c[i * 3 + 1], c[i * 3 + 2], new Vector3f()), 0.35F * s, 0.95F * s, s));
                continue;
            }
            out.addVertex(p, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(PackGlow.fade(0.35F * s), PackGlow.fade(0.95F * s), PackGlow.fade(s), 1).setUv(0.5F, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        }
    }
}
