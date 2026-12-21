package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The fog veil over the deep layer (plan "Deep layer": "below, obscured by fog so it doesn't ruin the theme of a biome
 * above it"): a few stacked navy sheets between {@code deepLayer.veilBottom} and {@code veilTop}, keyed only to the
 * camera's height (it reads no world data). From above they hide the slabs, all but a faint hint; from inside the layer
 * they are thinner, so the islands' undersides show dim overhead. Below the veil the fog closes to
 * {@code deepFogEnd} and turns deep blue, lifting to teal near the sea ({@code deepFogColor}, {@code deepFogColorSea}),
 * so the next slabs show.
 */
public final class DeepVeil {
    private DeepVeil() {}


    /** The veil sheets' own navy (they hide the layer from above, so they stay dark whatever the fog below). */
    private static final float NR = 0x0E / 255F, NG = 0x2A / 255F, NB = 0x3A / 255F;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DeepVeil::render);
        PackPass.replay(DeepVeil::render);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !below(e.getCamera())) return;
            float far = Math.min(e.getFarPlaneDistance(), UnderConfig.deepFogEnd());
            e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), far * (float) UnderConfig.deepFogStart()));
            e.setFarPlaneDistance(far);
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (!below(e.getCamera())) return;
            // deep blue under the veil, lifting to the sea's teal near the tears: moody, but the shapes read against it
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL, top = UnderConfig.veilBottom();
            float t = (float) Mth.clamp((top - e.getCamera().getPosition().y) / Math.max(1, top - sea), 0, 1);
            int a = UnderConfig.deepFogColor(), b = UnderConfig.deepFogColorSea();
            e.setRed(Mth.lerp(t, (a >> 16 & 255) / 255F, (b >> 16 & 255) / 255F));
            e.setGreen(Mth.lerp(t, (a >> 8 & 255) / 255F, (b >> 8 & 255) / 255F));
            e.setBlue(Mth.lerp(t, (a & 255) / 255F, (b & 255) / 255F));
        });
    }

    /** The camera in the End's open air under the veil. */
    private static boolean below(net.minecraft.client.Camera camera) {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.END && camera.getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE
                && camera.getPosition().y < UnderConfig.veilBottom();
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !UnderConfig.veil() || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.END) return;
        var cam = e.getCamera().getPosition();
        int lo = UnderConfig.veilBottom(), hi = UnderConfig.veilTop(), n = Math.max(1, UnderConfig.veilLayers());
        double total = UnderConfig.veilOpacity() * (cam.y < lo ? UnderConfig.veilFromBelow() : 1.0);
        if (total <= 0.001) return;
        float alpha = (float) (1 - Math.pow(1 - Math.min(0.999, total), 1.0 / n));
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = Math.max(fogStart + 1, RenderSystem.getShaderFogEnd());
        float[] fog = RenderSystem.getShaderFogColor();
        float reach = Math.min(fogEnd, mc.options.getEffectiveRenderDistance() * 16F);
        int rings = 24;
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int steps = 16;
        for (int k = 0; k < n; k++) {
            float y = (float) (lo + (hi - lo) * (k + 0.5) / n - cam.y);
            // concentric rings round the camera: navy near by, into the fog colour (and fading out) toward the fog's end
            for (int ri = 0; ri < rings; ri++) {
                float r0 = reach * ri / rings, r1 = reach * (ri + 1) / rings;
                for (int si = 0; si < steps * 2; si++) {
                    double a0 = si * Math.PI / steps, a1 = (si + 1) * Math.PI / steps;
                    vert(b, pose, r0, a0, y, alpha, fog, fogStart, fogEnd);
                    vert(b, pose, r1, a0, y, alpha, fog, fogStart, fogEnd);
                    vert(b, pose, r1, a1, y, alpha, fog, fogStart, fogEnd);
                    vert(b, pose, r0, a1, y, alpha, fog, fogStart, fogEnd);
                }
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    private static void vert(BufferBuilder b, Matrix4f pose, float r, double a, float y, float alpha, float[] fog, float fogStart, float fogEnd) {
        float x = (float) (Math.cos(a) * r), z = (float) (Math.sin(a) * r);
        float d = (float) Math.sqrt(x * x + y * y + z * z);
        float f = Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0, 1);
        b.addVertex(pose, x, y, z).setColor(Mth.lerp(f, NR, fog[0]), Mth.lerp(f, NG, fog[1]), Mth.lerp(f, NB, fog[2]), alpha * (1 - f * f));
    }
}
