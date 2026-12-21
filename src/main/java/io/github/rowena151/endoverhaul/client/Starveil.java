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
            if (k <= 0) {
                fallbackFog(e);
                return;
            }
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
        lastCull = System.nanoTime();
        return (SkyConfig.biomeBottom() >> 4) << 4;
    }

    /** When the vanilla renderer last ran the sky cull (the mixin calls {@link #cullFrom}); Sodium never does. */
    private static volatile long lastCull;
    private static Boolean sodium;

    /** Whether the sky sections are really being culled now: the vanilla renderer is drawing and the cull ran this second. */
    static boolean culling() {
        if (sodium == null) {
            var mods = net.neoforged.fml.ModList.get();
            sodium = mods != null && (mods.isLoaded("sodium") || mods.isLoaded("embeddium") || mods.isLoaded("rubidium"));
        }
        return SkyConfig.veilCull() && !sodium && System.nanoTime() - lastCull < 1_000_000_000L;
    }

    /**
     * Where the cull can't hide the sky (Sodium replaces the section renderer; or veilCull off), from under the veil the
     * terrain fog turns round (spherical) and ends short of biomeBottom overhead, so the islands fade into the fog colour
     * and Sodium's fog occlusion drops their sections. Sideways sight is cut only when the islands are near overhead.
     */
    private static void fallbackFog(ViewportEvent.RenderFog e) {
        if (!inEnd() || culling()) return;
        double y = e.getCamera().getPosition().y;
        if (y >= SkyConfig.veilBottom()) return;
        float gap = (float) (SkyConfig.biomeBottom() - y) - 8;
        float far = Math.min(e.getFarPlaneDistance(), Math.max(SkyConfig.veilFallbackFogMin(), gap));
        e.setFogShape(com.mojang.blaze3d.shaders.FogShape.SPHERE);
        e.setFarPlaneDistance(far);
        e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), far * 0.75F));
        e.setCanceled(true);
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
        float reach = Math.max(fogEnd * 1.15F, 64);
        float y = (float) (veil - cam.y);
        float time = (mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20F;
        // a grid fixed in the world (so the cloud patches don't swim as you move), drawn round the camera
        int cell = CELL, n = (int) Math.ceil(reach / cell) + 1;
        int gx = Mth.floor(cam.x / cell), gz = Mth.floor(cam.z / cell);
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Sheet sh = new Sheet(b, pose, cam.x, cam.z, y, alpha, fog, fogStart, fogEnd, reach, time, above);
        for (int i = -n; i < n; i++)
            for (int j = -n; j < n; j++) {
                int wx = (gx + i) * cell, wz = (gz + j) * cell;
                double nx = Math.min(Math.abs(wx - cam.x), Math.abs(wx + cell - cam.x)), nz = Math.min(Math.abs(wz - cam.z), Math.abs(wz + cell - cam.z));
                if (wx <= cam.x && cam.x <= wx + cell) nx = 0;
                if (wz <= cam.z && cam.z <= wz + cell) nz = 0;
                if (nx * nx + nz * nz > reach * reach) continue;
                sh.vert(wx, wz);
                sh.vert(wx + cell, wz);
                sh.vert(wx + cell, wz + cell);
                sh.vert(wx, wz + cell);
            }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** The sheet's grid cell, blocks. */
    private static final int CELL = 12;

    /** One frame's sheet: colours each world-grid vertex. */
    private record Sheet(BufferBuilder b, Matrix4f pose, double cx, double cz, float y, float alpha, float[] fog, float fogStart, float fogEnd,
            float reach, float time, boolean above) {
        void vert(int wx, int wz) {
            float x = (float) (wx - cx), z = (float) (wz - cz);
            float d = (float) Math.sqrt(x * x + z * z);
            float f = Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0, 1);
            // the sheet's edge melts away, so no rim stands against the sky
            float edge = 1 - smooth(Mth.clamp((d / reach - 0.72F) / 0.28F, 0, 1));
            float k, r, g, bl;
            if (above) {
                // a cloud floor: soft drifting patches, denser toward the horizon (seen at a grazing angle), its colour
                // dulling into the fog far off
                float cloud = (float) (0.65 * patch(wx / 56.0 + time * 0.02, wz / 56.0) + 0.35 * patch(wx / 19.0 - time * 0.035, wz / 19.0 + 7.3));
                float grazing = Mth.clamp(d / Math.max(1, Math.abs(y) * 6), 0, 1);
                k = Mth.clamp(alpha * (0.55F + 0.75F * cloud) + (1 - alpha) * grazing * 0.7F, 0, 0.97F) * edge;
                float lift = 0.12F * cloud; // the thick patches catch a little more light
                r = Mth.lerp(f * 0.85F, HR + lift * 0.6F, fog[0]);
                g = Mth.lerp(f * 0.85F, HG + lift, fog[1]);
                bl = Mth.lerp(f * 0.85F, HB + lift, fog[2]);
            } else {
                // from below, a faint tint that fades out with distance
                k = alpha * (1 - f * f) * edge;
                r = Mth.lerp(f, NR, fog[0]);
                g = Mth.lerp(f, NG, fog[1]);
                bl = Mth.lerp(f, NB, fog[2]);
            }
            b.addVertex(pose, x, y, z).setColor(r, g, bl, k);
        }
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    /** Smooth value noise in [0, 1] on a unit grid: the haze's patches. */
    static double patch(double x, double z) {
        int ix = Mth.floor(x), iz = Mth.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = rnd(ix, iz), b = rnd(ix + 1, iz), c = rnd(ix, iz + 1), d = rnd(ix + 1, iz + 1);
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static double rnd(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
