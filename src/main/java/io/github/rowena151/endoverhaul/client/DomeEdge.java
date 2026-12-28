package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.DomainSkyConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.BreathTide;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.domain.StormBreak;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The dome over a living domain (docs/04: "a faint dome-like distortion marks the edge from outside"): a faint,
 * shimmering wall of pale violet at the domain's radius, rising from the low islands to the breath layer and curving
 * inward over it, drawn only where it is within view. Stronger from outside than from in. It goes with the breath
 * layer: the server stops sending a domain's layer when its dragon dies, and the dome goes with it.
 */
public final class DomeEdge {
    private DomeEdge() {}

    /** Arc length of one wall segment, and height of one row, in blocks. */
    private static final double SEG = 8.0, ROW = 8.0;
    /** Over how many blocks, half of them on either side, it changes from how it looks from inside to how it does from outside. */
    private static final double CROSSING = 24;
    /** Rows of the inward curve over the breath layer. */
    private static final int CAP_ROWS = 6;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DomeEdge::render);
        PackPass.replay(DomeEdge::render); // under a shader pack: after it (client/PackPass)
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        if (!EndOverhaulConfig.domeEdge()) return;
        Minecraft mc = Minecraft.getInstance();
        int radius = DomainSync.clientLayerRadius;
        if (mc.level == null || mc.level.dimension() != Level.END || radius <= 0) return;
        float strength = (float) EndOverhaulConfig.domeStrength();
        // The dome stands as long as the storm does at the rim: it goes when the hole a dragon's death tears reaches it.
        strength *= (float) StormBreak.standing(BreathSky.sky(), radius, radius, DomainSkyConfig.params());
        if (strength <= 0.01F) return;
        var cam = e.getCamera().getPosition();
        double cx = DomainSync.clientLayerX, cz = DomainSync.clientLayerZ;
        double dist = Math.hypot(cam.x - cx, cam.z - cz);
        float view = Math.min(mc.options.getEffectiveRenderDistance() * 16.0F, 512.0F);
        if (Math.abs(dist - radius) > view) return;
        // on the way through it the one strength goes over into the other, so the whole wall doesn't dim in one frame
        float side = (float) Mth.clampedLerp(EndOverhaulConfig.domeInside(), 1, 0.5 + (dist - radius) / CROSSING);
        if (side <= 0) return;

        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = mc.level.getGameTime() + partial;
        double cloud = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        double bottom = EndOverhaulConfig.domeBottom(), curve = EndOverhaulConfig.domeCurve();
        // Rows: the wall from the bottom up to the breath layer, then the cap curving in over it.
        int wallRows = Math.max(1, Mth.ceil((cloud - bottom) / ROW));
        int rows = wallRows + CAP_ROWS;
        double[] ry = new double[rows + 1], rr = new double[rows + 1];
        for (int k = 0; k <= wallRows; k++) {
            ry[k] = Math.min(cloud, bottom + k * ROW);
            rr[k] = radius;
        }
        for (int k = 1; k <= CAP_ROWS; k++) {
            double phi = k / (double) CAP_ROWS * Math.PI / 2;
            ry[wallRows + k] = cloud + curve * Math.sin(phi);
            rr[wallRows + k] = radius - curve * (1 - Math.cos(phi));
        }
        // The arc within view of the camera, around the angle it stands at.
        double centre = Math.atan2(cam.z - cz, cam.x - cx);
        double half = Math.min(Math.PI, (view * 1.2) / radius);
        int segs = Mth.clamp(Mth.ceil(2 * half * radius / SEG), 4, 768);
        double step = 2 * half / segs;

        Matrix4f pose = new Matrix4f(); // camera rotation is already on the stack at this stage (see BreathSky)
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] prev = new float[rows + 1], cur = new float[rows + 1];
        double[] px = new double[rows + 1], pz = new double[rows + 1], qx = new double[rows + 1], qz = new double[rows + 1];
        boolean any = false;
        for (int i = 0; i <= segs; i++) {
            double a = centre - half + i * step;
            double cos = Math.cos(a), sin = Math.sin(a);
            for (int k = 0; k <= rows; k++) {
                qx[k] = cx + cos * rr[k];
                qz[k] = cz + sin * rr[k];
                cur[k] = alpha(qx[k], ry[k], qz[k], a * radius, time, cam.x, cam.y, cam.z, view, bottom, cloud + curve) * strength * side;
            }
            if (i > 0)
                for (int k = 0; k < rows; k++) {
                    if (prev[k] + prev[k + 1] + cur[k] + cur[k + 1] < 0.004F) continue;
                    vertex(b, pose, px[k] - cam.x, ry[k] - cam.y, pz[k] - cam.z, prev[k]);
                    vertex(b, pose, px[k + 1] - cam.x, ry[k + 1] - cam.y, pz[k + 1] - cam.z, prev[k + 1]);
                    vertex(b, pose, qx[k + 1] - cam.x, ry[k + 1] - cam.y, qz[k + 1] - cam.z, cur[k + 1]);
                    vertex(b, pose, qx[k] - cam.x, ry[k] - cam.y, qz[k] - cam.z, cur[k]);
                    any = true;
                }
            float[] t = prev;
            prev = cur;
            cur = t;
            double[] u = px;
            px = qx;
            qx = u;
            u = pz;
            pz = qz;
            qz = u;
        }
        var mesh = b.build();
        if (mesh != null && any) BufferUploader.drawWithShader(mesh);
        else if (mesh != null) mesh.close();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder b, Matrix4f pose, double x, double y, double z, float a) {
        // Pale violet, a touch bluer where the shimmer is strong.
        b.addVertex(pose, (float) x, (float) y, (float) z).setColor(0.80F - 0.10F * a, 0.72F, 1.0F, a);
    }

    /**
     * Opacity at a point of the dome: a slow shimmer (two drifting noises along the arc and up the wall), faded near
     * the bottom and top, with distance, and right up close so it never fills the screen.
     */
    static float alpha(double x, double y, double z, double along, double time, double camX, double camY, double camZ, float view,
            double bottom, double top) {
        double far = Math.sqrt((x - camX) * (x - camX) + (y - camY) * (y - camY) * 0.25 + (z - camZ) * (z - camZ));
        if (far >= view) return 0.0F;
        double n = noise(along / 26.0 + time * 0.010, y / 22.0 - time * 0.006) * 0.6 + noise(along / 9.0 - time * 0.017, y / 9.0 + time * 0.011) * 0.4;
        float shimmer = (float) (0.35 + 0.65 * n * n);
        float fadeFar = (float) Mth.clamp((view - far) / (view * 0.45), 0.0, 1.0);
        float fadeNear = (float) Mth.clamp((far - 3.0) / 12.0, 0.0, 1.0);
        float fadeLow = (float) Mth.clamp((y - bottom) / 48.0, 0.0, 1.0);
        float fadeTop = (float) Mth.clamp((top - y) / 24.0 + 0.15, 0.0, 1.0);
        return shimmer * fadeFar * fadeNear * fadeLow * fadeTop;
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
        long h = x * 0x632BE59BD9B4E019L ^ z * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }
}
