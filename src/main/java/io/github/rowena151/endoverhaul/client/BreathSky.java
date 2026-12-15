package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.domain.BreathTide;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The breath layer over a living domain, drawn as a sky of drifting dragon's breath at the tide's height: two thin
 * sheets of soft violet cloud, patchy (gaps show the void sky), fading out at the domain's edge and with distance.
 * Visible from the ground, from outside the domain and from above; the particles in {@link BreathLayer} add the
 * close-up texture when you fly into it.
 */
public final class BreathSky {
    private BreathSky() {}

    /** Cloud cell size in blocks: puffs are a few cells across. */
    private static final float CELL = 12.0F;
    /** Sheets: height offset from the tide, drift speed (blocks a tick), noise seed, opacity. */
    private static final float[][] SHEETS = {{0.0F, 0.030F, 0.0F, 0.42F}, {3.5F, 0.045F, 91.7F, 0.30F}};

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BreathSky::render);
    }

    /** Corner opacities, reused frame to frame. */
    private static float[] corners = new float[0];

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        int radius = DomainSync.clientLayerRadius;
        if (mc.level == null || mc.level.dimension() != Level.END || radius <= 0) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = mc.level.getGameTime() + partial;
        double cloud = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        var cam = e.getCamera().getPosition();
        float view = Math.min(mc.options.getEffectiveRenderDistance() * 16.0F, 512.0F);
        double cx = DomainSync.clientLayerX, cz = DomainSync.clientLayerZ;

        // Nothing of the layer in reach: skip the whole grid.
        if (Math.hypot(cam.x - cx, cam.z - cz) > radius + view) return;
        // This stage runs with the camera's rotation already on the model-view stack (LevelRenderer pushes it before
        // the section layers), so vertices go in camera-relative with no further transform.
        Matrix4f pose = new Matrix4f();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int cells = Mth.ceil(view / CELL), n = cells * 2 + 1;
        if (corners.length < n * n) corners = new float[n * n];
        float[] a = corners;
        for (float[] sheet : SHEETS) {
            float y = (float) (cloud + sheet[0] - cam.y);
            double drift = time * sheet[1];
            // The grid is fixed in the world (not the camera), so puffs don't swim as you move. Each corner's opacity is
            // worked out once and shared by the four cells that meet there.
            int gx0 = Mth.floor(cam.x / CELL) - cells, gz0 = Mth.floor(cam.z / CELL) - cells;
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    a[i * n + j] = alpha((gx0 + i) * (double) CELL, (gz0 + j) * (double) CELL, drift, sheet, cx, cz, radius, cam.x, cam.z, view);
            for (int i = 0; i < n - 1; i++) {
                for (int j = 0; j < n - 1; j++) {
                    float a00 = a[i * n + j], a10 = a[(i + 1) * n + j], a11 = a[(i + 1) * n + j + 1], a01 = a[i * n + j + 1];
                    if (a00 + a10 + a11 + a01 < 0.01F) continue;
                    double x0 = (gx0 + i) * (double) CELL, z0 = (gz0 + j) * (double) CELL, x1 = x0 + CELL, z1 = z0 + CELL;
                    vertex(b, pose, x0 - cam.x, y, z0 - cam.z, a00);
                    vertex(b, pose, x0 - cam.x, y, z1 - cam.z, a01);
                    vertex(b, pose, x1 - cam.x, y, z1 - cam.z, a11);
                    vertex(b, pose, x1 - cam.x, y, z0 - cam.z, a10);
                }
            }
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder b, Matrix4f pose, double x, float y, double z, float a) {
        // Dragon's breath: magenta-violet, a touch lighter in the thick of a puff.
        b.addVertex(pose, (float) x, y, (float) z).setColor(0.72F + 0.12F * a, 0.36F + 0.10F * a, 0.86F, a);
    }

    /** Opacity at world (x, z): drifting noise, cut into puffs, faded at the domain's edge and near the view's end. */
    static float alpha(double x, double z, double drift, float[] sheet, double cx, double cz, int radius, double camX, double camZ, float view) {
        double edge = radius - Math.hypot(x - cx, z - cz);
        if (edge <= 0) return 0.0F;
        double far = Math.hypot(x - camX, z - camZ);
        if (far >= view) return 0.0F;
        double n = noise((x + drift) / 70.0 + sheet[2], (z + drift * 0.6) / 70.0) * 0.65 + noise((x - drift) / 23.0, (z + drift) / 23.0 + sheet[2]) * 0.35;
        float puff = (float) Mth.clamp((n - 0.42) / 0.30, 0.0, 1.0);
        puff = puff * puff * (3 - 2 * puff);
        float fade = (float) Mth.clamp(edge / 64.0, 0.0, 1.0) * (float) Mth.clamp((view - far) / (view * 0.35), 0.0, 1.0);
        return puff * fade * sheet[3];
    }

    /** Smooth value noise in 0..1. */
    private static double noise(double x, double z) {
        int xi = Mth.floor(x), zi = Mth.floor(z);
        double fx = x - xi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(xi, zi), b = hash(xi + 1, zi), c = hash(xi, zi + 1), d = hash(xi + 1, zi + 1);
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static double hash(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }
}
