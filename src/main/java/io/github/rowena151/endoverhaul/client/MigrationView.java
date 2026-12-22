package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.MigrationConfig;
import io.github.rowena151.endoverhaul.migration.MigrationMap;
import io.github.rowena151.endoverhaul.migration.MigrationRoute;
import io.github.rowena151.endoverhaul.migration.Migrations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The currents of the migration routes (docs/22), so a player can find one, see which way it runs and stay in it: long pale
 * streaks of wind that slide along it, thin as threads, a loose bundle of them on a flyway and a few on a Moonfish round.
 */
public final class MigrationView {
    private MigrationView() {}

    /** Blocks between the points a streak is drawn through, a streak's own length, and the gap to the next on its thread. */
    private static final double STEP = 4, STREAK = 26, EVERY = 68;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MigrationView::render);
        PackPass.replay(MigrationView::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> Migrations.client = Migrations.View.EMPTY);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        var routes = Migrations.client.routes();
        double strength = MigrationConfig.streaks();
        if (routes.isEmpty() || strength <= 0 || !MigrationConfig.on() || mc.level == null || mc.level.dimension() != Level.END) return;
        Vec3 cam = e.getCamera().getPosition();
        double now = mc.level.getGameTime() % 1_000_000L + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Migrations.Shown s : routes) draw(b, s, cam, now, strength);
        var mesh = b.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void draw(BufferBuilder b, Migrations.Shown s, Vec3 cam, double now, double strength) {
        MigrationRoute r = s.route();
        double view = MigrationConfig.view();
        MigrationRoute.Near n = r.near(cam.x, cam.y, cam.z);
        if (n.distance() > view) return;
        boolean flyway = s.kind() == MigrationMap.Kind.FLYWAY;
        MigrationConfig.Lane lane = MigrationConfig.lane(s.kind());
        int threads = flyway ? 7 : 3;
        double wide = Math.max(2, lane.radius() * 0.75), flow = Math.max(lane.pushMax(), lane.pace()), len = r.length();
        double mid = n.along() * len, from = Math.floor((mid - view) / STEP) * STEP, to = mid + view;
        if (r.closed()) {
            from = Math.max(from, mid - len / 2);
            to = Math.min(to, mid + len / 2);
        } else {
            from = Math.max(from, 0);
            to = Math.min(to, len);
        }
        double[][] was = new double[threads][];
        float[] wasA = new float[threads];
        for (double d = from; d <= to + STEP; d += STEP) {
            double at = Math.min(d, to);
            double[] c = r.point(at / len), h = r.heading(at / len);
            double flat = Math.max(1e-4, Math.hypot(h[0], h[2])), sx = -h[2] / flat, sz = h[0] / flat;
            for (int t = 0; t < threads; t++) {
                double turn = t * Math.PI * 2 / threads + at * 0.012 + Math.sin(at * 0.021 + t * 2.4) * 0.8, out = wide * (0.45 + 0.55 * Math.abs(Math.sin(t * 1.9 + at * 0.007)));
                double across = Math.cos(turn) * out, up = Math.sin(turn) * out * 0.6;
                double[] p = {c[0] + sx * across - cam.x, c[1] + up - cam.y, c[2] + sz * across - cam.z};
                // Each thread is a string of streaks sliding down the current, bright at the head and thinning out behind it.
                double q = Mth.positiveModulo(at - now * flow * (0.9 + 0.05 * t) + t * 37.0, EVERY);
                double a = q > STREAK ? 0 : Math.pow(q / STREAK, 1.3) * Mth.clamp((STREAK - q) / 3, 0, 1);
                double off = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
                a = (0.12 + 0.88 * a) * strength * Mth.clamp((view - off) / (view * 0.4), 0, 1) * Mth.clamp((off - 1.5) / 5, 0, 1);
                if (was[t] != null && a + wasA[t] > 0.01) band(b, was[t], p, wasA[t], (float) a, flyway);
                was[t] = p;
                wasA[t] = (float) a;
            }
        }
    }

    /** One piece of a thread from {@code p} to {@code q} (from the camera), its flat side to the eye and never thinner than a pixel or so. */
    private static void band(BufferBuilder b, double[] p, double[] q, float a, float c, boolean flyway) {
        double dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2];
        double nx = dy * p[2] - dz * p[1], ny = dz * p[0] - dx * p[2], nz = dx * p[1] - dy * p[0], l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-6) return;
        point(b, p, nx / l, ny / l, nz / l, 1, a, flyway);
        point(b, p, nx / l, ny / l, nz / l, -1, a, flyway);
        point(b, q, nx / l, ny / l, nz / l, -1, c, flyway);
        point(b, q, nx / l, ny / l, nz / l, 1, c, flyway);
    }

    private static void point(BufferBuilder b, double[] p, double nx, double ny, double nz, int side, float a, boolean flyway) {
        double w = side * Math.max(0.03, Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]) * 0.0022);
        // Pale, as all that hurts no one: a flyway's a cold white, a round's a little bluer.
        b.addVertex((float) (p[0] + nx * w), (float) (p[1] + ny * w), (float) (p[2] + nz * w)).setColor(flyway ? 0.92F : 0.76F, flyway ? 0.98F : 0.9F, 1F, a);
    }
}
