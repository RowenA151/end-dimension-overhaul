package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.skylayer.ThermalSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The Breath Thermals (docs/22) as something you can see and aim for: a soft shaft of cyan light, long pale streaks
 * climbing it, hoops of breath riding up, and a bright ring drawing in at its foot. While the dragon fights the whole
 * column runs down instead, in violet. Drawn from what {@link ThermalSync} sent as a few hundred flat quads a column: no
 * particles, nothing kept between frames. Seen from the other side of the Starveil only its near part shows.
 */
public final class ThermalView {
    private ThermalView() {}

    private static final float[] UP = {0x3F / 255F, 0xE6 / 255F, 0xD2 / 255F}, UP_TIP = {0xC8 / 255F, 1.0F, 0xF6 / 255F};
    private static final float[] DOWN = {0x7A / 255F, 0x5C / 255F, 0xE6 / 255F}, DOWN_TIP = {0xD8 / 255F, 0xCC / 255F, 1.0F};
    private static final int RING = 20;
    /** The wall round an eye in the column: this many steps of so many blocks up and down from it. */
    private static final int WALL = 10;
    private static final float WALL_STEP = 1.6F;
    private static final float[] COS = new float[RING + 1], SIN = new float[RING + 1];

    static {
        for (int i = 0; i <= RING; i++) {
            COS[i] = (float) Math.cos(i * Math.PI * 2 / RING);
            SIN[i] = (float) Math.sin(i * Math.PI * 2 / RING);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ThermalView::render);
        PackPass.replay(ThermalView::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ThermalSync.client = ThermalSync.View.EMPTY);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        ThermalSync.View v = ThermalSync.client;
        Minecraft mc = Minecraft.getInstance();
        float glow = (float) SkyConfig.thermalGlow(), view = SkyConfig.thermalViewDistance();
        if (v.columns().length == 0 || glow <= 0 || view <= 0 || mc.level == null || mc.level.dimension() != Level.END) return;
        Vec3 cam = e.getCamera().getPosition();
        double time = (mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20.0;
        BufferBuilder b = null;
        for (int i = 0; i + 3 < v.columns().length; i += 4) {
            float x = (float) (v.columns()[i] + 0.5 - cam.x), z = (float) (v.columns()[i + 1] + 0.5 - cam.z);
            float d = (float) Math.sqrt(x * x + z * z);
            if (d >= view) continue;
            if (b == null) b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            new Column(b, x, z, d, v.columns()[i + 2], v.columns()[i + 3], cam.y, v.down(), glow * Mth.clamp((view - d) / (view * 0.25F), 0, 1), time, i).draw();
        }
        if (b == null) return;
        var mesh = b.build();
        if (mesh == null) return;
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** One thermal this frame: its foot's middle (x, z) from the camera, {@code d} away, from {@code bottom} to {@code top}. */
    private record Column(BufferBuilder b, float x, float z, float d, int bottom, int top, double camY, boolean down, float glow, double time, int seed) {
        void draw() {
            float[] body = down ? DOWN : UP, tip = down ? DOWN_TIP : UP_TIP;
            float tall = top - bottom, sx = d < 0.01F ? 1 : -z / d, sz = d < 0.01F ? 0 : x / d; // across the line of sight
            // the shaft: two soft-edged sheets facing the eye, a wide faint one and a narrow bright one; thinned with the eye inside
            float in = Mth.clamp((d - 1.2F) / 6, 0, 1);
            int parts = 12;
            for (int p = 0; p < parts; p++) {
                float h0 = tall * p / parts, h1 = tall * (p + 1) / parts;
                float a0 = shaft(h0 / tall), a1 = shaft(h1 / tall);
                sheet(h0, h1, sx, sz, 3.2F, a0 * 0.30F * in, a1 * 0.30F * in, body);
                sheet(h0, h1, sx, sz, 1.1F, a0 * 0.34F * in, a1 * 0.34F * in, tip);
            }
            if (in < 1) round((float) (camY - bottom), tall, 1 - in, body, tip);
            // the streaks: each climbs its own line up the column, winding slowly, bright at its head
            int n = SkyConfig.thermalStreaks();
            float thin = Math.max(0.035F, d * 0.0011F);
            for (int k = 0; k < n; k++) {
                float r1 = rnd(k, 1), r2 = rnd(k, 2), r3 = rnd(k, 3);
                float len = 5 + 9 * r1, run = tall + len;
                float at = (float) ((time * (9 + 9 * r2) + r3 * run * 7) % run);
                float head = down ? tall - at : at, tail = down ? Math.min(tall, head + len) : Math.max(0, head - len);
                head = Mth.clamp(head, 0, tall);
                float r = 0.35F + 1.25F * (float) Math.sqrt(rnd(k, 4)), a = rnd(k, 5) * 6.283F;
                float ha = a + head * 0.05F, ta = a + tail * 0.05F;
                float hx = x + Mth.cos(ha) * r, hz = z + Mth.sin(ha) * r, tx = x + Mth.cos(ta) * r, tz = z + Mth.sin(ta) * r;
                float hl = Math.max(0.05F, (float) Math.sqrt(hx * hx + hz * hz)), wx = -hz / hl * thin, wz = hx / hl * thin;
                float hy = y(head), ty = y(tail), bright = glow * (0.6F + 0.4F * r2) * Mth.clamp(hl / 1.5F, 0.15F, 1);
                float ea = bright * seen(head) * Mth.clamp((tall - head) / 10, 0, 1);
                vert(hx - wx, hy, hz - wz, tip, ea);
                vert(hx + wx, hy, hz + wz, tip, ea);
                vert(tx + wx, ty, tz + wz, body, 0);
                vert(tx - wx, ty, tz - wz, body, 0);
            }
            // hoops of breath riding the column
            float gap = 22, off = (float) ((time * 7) % gap);
            for (float h = down ? gap - off : off; h < tall; h += gap) {
                float a = glow * 0.55F * seen(h) * Mth.clamp(h / 12, 0, 1) * Mth.clamp((tall - h) / 14, 0, 1);
                hoop(h, 1.75F, 1.75F + 0.12F, 0.5F, a, body);
            }
            // the foot: a bright ring on the deck's top, and wider ones drawing in to it (or driven out of it)
            float beat = 0.8F + 0.2F * (float) Math.sin(time * 2.4);
            float s = seen(0);
            flat(0.2F, 1.9F, 2.5F, 0, glow * 0.95F * beat * s, tip, body);
            flat(0.2F, 2.5F, 5.2F, glow * 0.55F * beat * s, 0, body, body);
            hoop(0, 2.2F, 3.4F, 2.4F, glow * 0.5F * s, body);
            for (int k = 0; k < 3; k++) {
                float t = (float) ((time * 0.45 + k / 3.0) % 1), r = 2.4F + 7.0F * (down ? t : 1 - t), a = glow * 0.7F * s * Mth.sin(t * 3.1416F);
                flat(0.15F, r, r + 0.35F + 0.4F * r / 9, a, a * 0.2F, tip, body);
            }
            // where it lets go, over the crag: one ring opening out
            float t = (float) ((time * 0.5) % 1);
            hoop(tall - 4 + 4 * t, 1.7F + 1.6F * t, 1.8F + 1.9F * t, 0.4F, glow * 0.6F * (1 - t) * seen(tall), tip);
        }

        /** The column's wall as seen from in it or right beside it ({@code k} 1 inside): veils of breath winding up all round the eye. */
        private void round(float eye, float tall, float k, float[] body, float[] tip) {
            for (int p = -WALL; p < WALL; p++) {
                float h0 = eye + p * WALL_STEP, h1 = h0 + WALL_STEP;
                if (h0 < 0 || h1 > tall) continue;
                for (int i = 0; i < RING; i++) {
                    wall(eye, h0, i, tall, k, body, tip);
                    wall(eye, h0, i + 1, tall, k, body, tip);
                    wall(eye, h1, i + 1, tall, k, body, tip);
                    wall(eye, h1, i, tall, k, body, tip);
                }
            }
        }

        private void wall(float eye, float h, int i, float tall, float k, float[] body, float[] tip) {
            double a = i % RING * Math.PI * 2 / RING, up = down ? -time : time;
            float veil = (float) (0.5 + 0.3 * Math.sin(2 * a + h * 0.22 - up * 2.2) + 0.2 * Math.sin(3 * a - h * 0.41 + up * 3.7));
            veil *= veil;
            float off = Math.abs(h - eye) / (WALL * WALL_STEP), ends = Mth.clamp(h / 8, 0, 1) * Mth.clamp((tall - h) / 10, 0, 1);
            // clear where it is seen edge-on, so from just outside it shows no hard side
            float wx = x + COS[i] * 1.9F, wz = z + SIN[i] * 1.9F;
            float facing = Math.min(1, 1.4F * Math.abs(wx * COS[i] + wz * SIN[i]) / Math.max(0.05F, (float) Math.sqrt(wx * wx + wz * wz)));
            float al = glow * k * seen(h) * ends * (0.05F + 0.5F * veil) * (1 - off * off) * facing;
            float t = veil * 0.6F;
            b.addVertex(wx, y(h), wz).setColor(Mth.lerp(t, body[0], tip[0]), Mth.lerp(t, body[1], tip[1]), Mth.lerp(t, body[2], tip[2]),
                    Mth.clamp(al, 0, 1));
        }

        /** The shaft's strength up its height: full at the foot, easing off to the top. */
        private float shaft(float t) {
            return glow * seen(t * (top - bottom)) * (1 - 0.45F * t) * Mth.clamp((1 - t) * 8, 0, 1);
        }

        /** The Starveil between the eye and height {@code h}: from below the column fades out into the band, from above its foot is dim. */
        private float seen(float h) {
            if (!SkyConfig.veil()) return 1;
            double wy = bottom + h;
            int lo = SkyConfig.veilBottom(), veil = SkyConfig.veilY();
            if (camY < lo) return (float) Mth.clamp((veil - wy) / (veil - lo), 0, 1);
            if (camY > veil) return wy >= veil ? 1 : (float) Math.max(0.35, 1 - (veil - wy) / 24 * 0.65);
            return 1;
        }

        private float y(float h) {
            return (float) (bottom + h - camY);
        }

        private float rnd(int k, int salt) {
            long h = (k * 31L + salt) * 0x9E3779B97F4A7C15L + seed * 0xC2B2AE3D27D4EB4FL;
            h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
            h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
            return ((h ^ (h >>> 31)) >>> 40) / (float) (1 << 24);
        }

        private void vert(float vx, float vy, float vz, float[] c, float a) {
            b.addVertex(vx, vy, vz).setColor(c[0], c[1], c[2], Mth.clamp(a, 0, 1));
        }

        /** An upright sheet across the line of sight, clear at both edges. */
        private void sheet(float h0, float h1, float sx, float sz, float half, float a0, float a1, float[] c) {
            float y0 = y(h0), y1 = y(h1);
            for (int s = -1; s <= 1; s += 2) {
                float ex = x + sx * half * s, ez = z + sz * half * s;
                vert(x, y0, z, c, a0);
                vert(ex, y0, ez, c, 0);
                vert(ex, y1, ez, c, 0);
                vert(x, y1, z, c, a1);
            }
        }

        /** An upright band round the column, {@code r0} at its foot and {@code r1} at its top, fading upward. */
        private void hoop(float h, float r0, float r1, float high, float a, float[] c) {
            if (a < 0.01F) return;
            float y0 = y(h), y1 = y(h + high);
            for (int i = 0; i < RING; i++) {
                vert(x + COS[i] * r0, y0, z + SIN[i] * r0, c, a);
                vert(x + COS[i + 1] * r0, y0, z + SIN[i + 1] * r0, c, a);
                vert(x + COS[i + 1] * r1, y1, z + SIN[i + 1] * r1, c, 0);
                vert(x + COS[i] * r1, y1, z + SIN[i] * r1, c, 0);
            }
        }

        /** A flat ring, from {@code r0} to {@code r1}. */
        private void flat(float h, float r0, float r1, float a0, float a1, float[] c0, float[] c1) {
            if (a0 < 0.01F && a1 < 0.01F) return;
            float yy = y(h);
            for (int i = 0; i < RING; i++) {
                vert(x + COS[i] * r0, yy, z + SIN[i] * r0, c0, a0);
                vert(x + COS[i + 1] * r0, yy, z + SIN[i + 1] * r0, c0, a0);
                vert(x + COS[i + 1] * r1, yy, z + SIN[i + 1] * r1, c1, a1);
                vert(x + COS[i] * r1, yy, z + SIN[i] * r1, c1, a1);
            }
        }
    }
}
