package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import net.minecraft.client.Camera;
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
 * The Starveil (docs/22): what hides the sky layer from the islands. Keyed only to the camera's height; it reads no
 * world data.
 * <ul>
 *   <li>Under the veil ({@code skyLayer.veilBottom}), the sky's chunk sections are not drawn at all
 *       ({@code mixin/LevelRendererSkyCullMixin}), and a faint sheet at {@code veilY} tints the sky.</li>
 *   <li>Inside the band ({@code veilBottom}..{@code veilTop}), the fog closes to {@code bandFogEnd} in navy #0E2A3A,
 *       thickest at the sheet.</li>
 *   <li>Over it, the sheet is a pale haze ({@code veilOpacityAbove}) the islands below show dimly through.</li>
 * </ul>
 */
public final class Starveil {
    private Starveil() {}

    private static final float NR = 0x0E / 255F, NG = 0x2A / 255F, NB = 0x3A / 255F;
    /** The haze seen from above: a pale abyss cyan dulled toward navy. */
    private static final float HR = 0x6F / 255F, HG = 0x9C / 255F, HB = 0xA4 / 255F;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Starveil::render);
        PackPass.replay(Starveil::render);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
            float k = band(e.getCamera());
            if (k <= 0) return;
            float far = Mth.lerp(k, e.getFarPlaneDistance(), Math.min(e.getFarPlaneDistance(), SkyConfig.bandFogEnd()));
            e.setFarPlaneDistance(far);
            e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), far * 0.2F));
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            float k = band(e.getCamera());
            if (k <= 0) return;
            e.setRed(Mth.lerp(k, e.getRed(), NR));
            e.setGreen(Mth.lerp(k, e.getGreen(), NG));
            e.setBlue(Mth.lerp(k, e.getBlue(), NB));
        });
    }

    private static boolean inEnd() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.END && SkyConfig.veil();
    }

    /** How deep in the veil band the camera is: 0 outside it, 1 at the sheet. */
    static float band(Camera camera) {
        if (!inEnd() || camera.getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return 0;
        double y = camera.getPosition().y;
        int lo = SkyConfig.veilBottom(), hi = SkyConfig.veilTop(), mid = SkyConfig.veilY();
        if (y <= lo || y >= hi) return 0;
        double t = y < mid ? (y - lo) / Math.max(1, mid - lo) : (hi - y) / Math.max(1, hi - mid);
        return (float) Mth.clamp(t * 1.5, 0, 1);
    }

    /** Sections whose origin y is at or above the returned y are not drawn; MAX_VALUE: draw all. */
    public static int cullFrom(Camera camera) {
        if (!SkyConfig.veilCull() || !inEnd() || camera.getPosition().y >= SkyConfig.veilBottom()) return Integer.MAX_VALUE;
        return (SkyConfig.biomeBottom() >> 4) << 4;
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred() || !inEnd()) return;
        Minecraft mc = Minecraft.getInstance();
        var cam = e.getCamera().getPosition();
        int veil = SkyConfig.veilY();
        boolean above = cam.y > veil;
        float alpha = (float) (above ? SkyConfig.veilOpacityAbove() : SkyConfig.veilOpacityBelow());
        // inside the band the fog does the hiding
        if (alpha <= 0.001 || (cam.y > SkyConfig.veilBottom() && cam.y < SkyConfig.veilTop())) return;
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = Math.max(fogStart + 1, RenderSystem.getShaderFogEnd());
        float[] fog = RenderSystem.getShaderFogColor();
        float reach = mc.options.getEffectiveRenderDistance() * 16F * 1.5F;
        float y = (float) (veil - cam.y);
        float r0c = above ? HR : NR, g0c = above ? HG : NG, b0c = above ? HB : NB;
        int rings = 24, steps = 16;
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int ri = 0; ri < rings; ri++) {
            float r0 = reach * ri / rings, r1 = reach * (ri + 1) / rings;
            for (int si = 0; si < steps * 2; si++) {
                double a0 = si * Math.PI / steps, a1 = (si + 1) * Math.PI / steps;
                vert(b, pose, r0, a0, y, alpha, fog, fogStart, fogEnd, r0c, g0c, b0c, above);
                vert(b, pose, r1, a0, y, alpha, fog, fogStart, fogEnd, r0c, g0c, b0c, above);
                vert(b, pose, r1, a1, y, alpha, fog, fogStart, fogEnd, r0c, g0c, b0c, above);
                vert(b, pose, r0, a1, y, alpha, fog, fogStart, fogEnd, r0c, g0c, b0c, above);
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    private static void vert(BufferBuilder b, Matrix4f pose, float r, double a, float y, float alpha, float[] fog, float fogStart, float fogEnd,
            float cr, float cg, float cb, boolean above) {
        float x = (float) (Math.cos(a) * r), z = (float) (Math.sin(a) * r);
        float d = (float) Math.sqrt(x * x + z * z);
        // from above, the haze thickens with distance (a cloud floor); from below it is a faint tint that fades out
        float f = Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0, 1);
        float k = above ? Math.min(1, alpha + (1 - alpha) * f * 0.8F) : alpha * (1 - f * f);
        b.addVertex(pose, x, y, z).setColor(Mth.lerp(f, cr, fog[0]), Mth.lerp(f, cg, fog[1]), Mth.lerp(f, cb, fog[2]), k);
    }
}
