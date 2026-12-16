package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.BreathDeck;
import io.github.rowena151.endoverhaul.domain.BreathTide;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The breath storm over a living domain, drawn as bodies of cloud at the tide's height: storm cells built of chunky
 * boxes (slabs, lumps, towers, thin wisps at the fringe), dark violet above and magenta beneath, that drift in from
 * the domain's rim to the eye over its centre on a slight spiral ({@link BreathDeck} has the maths). Thin and
 * scattered at the low tide, a heavy towering deck at the high one. The mesh is rebuilt a few times a second (sorted
 * far to near, faded with distance and at the fog's end) and glides with the drift in between. Visible from the
 * ground, from outside the domain and from above; the particles in {@link BreathLayer} add the close-up texture.
 */
public final class BreathSky {
    private BreathSky() {}

    /** Bodies and wisps: the bodies write depth (they hide what is behind them), the wisps only blend. */
    private static VertexBuffer cores, wisps;
    private static boolean hasCores, hasWisps;
    private static double builtX = Double.NaN, builtY, builtZ, builtTime;
    private static long builtKey;
    /** A face is left out of the mesh only when the camera is this far behind it (it may move before the next build). */
    private static final float FACE_MARGIN = 14.0F;
    private static final double MOVE_REBUILD = 8.0;

    /** Underside, top of the deck, and the inner glow: r, g, b. */
    private static final float[] LOW = {0.74F, 0.30F, 0.86F}, HIGH = {0.19F, 0.09F, 0.31F}, GLOW = {1.0F, 0.80F, 1.0F};

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BreathSky::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> builtX = Double.NaN);
    }

    /** The storm's strength now (0..1), from the tide. */
    static double strength(Level level) {
        return BreathDeck.strength(DomainSync.clientTideAmplitude <= 0 ? 1.0 : BreathTide.level(level.getDayTime()), EndOverhaulConfig.deckParams());
    }

    private static boolean shown(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.END && DomainSync.clientLayerRadius > 0 && EndOverhaulConfig.deck()
                && mc.options.getCloudsType() != CloudStatus.OFF;
    }

    /** How far the deck rises over the tide's height at this strength, blocks (its towers' tops). */
    private static double thickness(double strength) {
        return 14 + 44 * strength;
    }

    /**
     * 0..1: how deep in the deck's haze the eye is (inside the domain, between the deck's bottom and its towers' tops,
     * scaled by the storm's strength). {@link StormFog} thickens the fog by it, so the inside of a body is never seen.
     */
    static float haze(Vec3 eye) {
        Minecraft mc = Minecraft.getInstance();
        if (!shown(mc)) return 0.0F;
        BreathDeck.Params p = EndOverhaulConfig.deckParams();
        double radius = DomainSync.clientLayerRadius, r = Math.hypot(eye.x - DomainSync.clientLayerX, eye.z - DomainSync.clientLayerZ);
        double s = strength(mc.level);
        double base = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        double top = base + thickness(s) * 0.6;
        double in = Mth.clamp((eye.y - (base - 6)) / 8.0, 0, 1) * Mth.clamp((top - eye.y) / 12.0, 0, 1);
        double edge = Mth.clamp((radius - r) / Math.max(1, p.rimFade()), 0, 1) * Mth.clamp((r - p.eye()) / Math.max(1, p.eyeFade()), 0, 1);
        return (float) (in * edge * s);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (!shown(mc)) return;
        int radius = DomainSync.clientLayerRadius;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = mc.level.getGameTime() + partial;
        Vec3 cam = e.getCamera().getPosition();
        double cx = DomainSync.clientLayerX + 0.5, cz = DomainSync.clientLayerZ + 0.5;
        float view = (float) Mth.clamp(mc.options.getEffectiveRenderDistance() * 24.0, 256.0, Math.max(256, EndOverhaulConfig.deckView()));
        if (Math.hypot(cam.x - cx, cam.z - cz) > radius + view) return;
        BreathDeck.Params p = EndOverhaulConfig.deckParams();
        boolean fast = mc.options.getCloudsType() == CloudStatus.FAST;
        long key = ((long) DomainSync.clientLayerX * 31 + DomainSync.clientLayerZ) * 31 + radius * 7L + (fast ? 1 : 0) + Float.floatToIntBits(view);
        if (Double.isNaN(builtX) || key != builtKey || time - builtTime >= EndOverhaulConfig.deckRebuildTicks() || time < builtTime
                || cam.distanceToSqr(builtX, builtY, builtZ) > MOVE_REBUILD * MOVE_REBUILD) {
            build(mc, cam, time, cx, cz, radius, view, fast, p);
            builtKey = key;
        }
        if (!hasCores && !hasWisps) return;
        // Between builds the whole mesh glides with the drift where the camera is: the cells in view all move very
        // nearly that way, and a build is never more than a few ticks old.
        double[] drift = BreathDeck.drift(cam.x - cx, cam.z - cz, radius, p);
        double dt = time - builtTime;
        // This stage runs with the camera's rotation already on the model-view stack (LevelRenderer pushes it before
        // the section layers); the mesh is relative to where the camera stood when it was built.
        Matrix4f pose = new Matrix4f(RenderSystem.getModelViewMatrix())
                .translate((float) (builtX - cam.x + drift[0] * dt), (float) (builtY - cam.y), (float) (builtZ - cam.z + drift[1] * dt));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (hasCores) {
            RenderSystem.depthMask(true);
            cores.bind();
            cores.drawWithShader(pose, RenderSystem.getProjectionMatrix(), GameRenderer.getPositionColorShader());
        }
        if (hasWisps) {
            RenderSystem.depthMask(false);
            wisps.bind();
            wisps.drawWithShader(pose, RenderSystem.getProjectionMatrix(), GameRenderer.getPositionColorShader());
        }
        VertexBuffer.unbind();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /** Scratch for a build: each box is 12 floats (min corner, max corner, four colour terms, alpha, glow). */
    private static float[] boxes = new float[12 * 512];
    private static long[] order = new long[512];

    private static void build(Minecraft mc, Vec3 cam, double time, double cx, double cz, int radius, float view, boolean fast, BreathDeck.Params p) {
        double strength = strength(mc.level);
        double base = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        long seed = BreathDeck.mix(DomainSync.clientLayerX, DomainSync.clientLayerZ);
        double fastShare = EndOverhaulConfig.deckFastShare();
                // Only a close fog (a grove's haze, a storm's) pulls the deck in; the End's ordinary fog does not, so the deck
        // reads across the sky like vanilla's clouds and fades softly with distance instead.
        float fogEnd = RenderSystem.getShaderFogEnd();
        float limit = fogEnd < EndOverhaulConfig.deckFogNear() ? Math.min(view, Math.max(48.0F, fogEnd * 1.5F)) : view;
        float opacity = (float) EndOverhaulConfig.deckOpacity();
        double flashChance = EndOverhaulConfig.deckFlashChance();
        double tall = thickness(strength);
        int n = 0, coreCount = 0;
        // Only the lanes that pass near the camera, and near the centre (where every lane meets) only cells in reach.
        double camR = Math.hypot(cam.x - cx, cam.z - cz), reach = limit + 120;
        int[] lanes = BreathDeck.lanes(camR, Math.atan2(cam.z - cz, cam.x - cx), reach, radius, p);
        int all = BreathDeck.cells(radius, p);
        // Near the centre every lane is in play: a cell's life alone (no curve, no cell) says whether it is in reach.
        double[] window = BreathDeck.lifeWindow(camR, reach, radius, p);
        for (int k = lanes[0]; k <= lanes[1]; k++) {
            int i = all > 0 ? k % all : k;
            double life = BreathDeck.life(seed, i, time, p);
            if (life < window[0] - 1.0E-9 || life > window[1] + 1.0E-9) continue;
            if (fast && BreathDeck.unit(BreathDeck.mix(seed, i), 9) >= fastShare) continue; // Clouds: Fast draws fewer
            BreathDeck.Cell c = BreathDeck.cell(seed, i, time, radius, strength, p);
            if (c.weight() <= 0.01) continue;
            double wx = cx + c.x() - cam.x, wz = cz + c.z() - cam.z;
            double far = Math.hypot(wx, wz);
            if (far > limit + 80) continue;
            // A cell gathers as it leaves the rim and is at its fullest by a third of the way in.
            double grow = Math.min(1.0, c.life() * 3.0 + 0.1) * Math.min(1.0, (radius - c.distance()) / Math.max(1, p.rimFade()) + 0.15);
            float flash = (float) BreathDeck.flash(seed, i, time, strength, flashChance);
            List<BreathDeck.Box> shape = BreathDeck.shape(c.shape(), grow, strength);
            for (BreathDeck.Box box : shape) {
                if (fast && !box.core()) continue;
                double bx = wx + box.x(), bz = wz + box.z(), by = base + box.y() - cam.y;
                double d = Math.sqrt(bx * bx + bz * bz + (by + box.sy() / 2) * (by + box.sy() / 2) * 0.25);
                float fade = (float) Mth.clamp((limit - d) / (limit * 0.25), 0.0, 1.0);
                float a = (float) c.weight() * fade * (box.core() ? opacity : opacity * (0.28F + 0.22F * box.shade()));
                if (a < 0.012F) continue;
                if ((n + 1) * 12 > boxes.length) {
                    boxes = Arrays.copyOf(boxes, boxes.length * 2);
                    order = Arrays.copyOf(order, order.length * 2);
                }
                int o = n * 12;
                boxes[o] = (float) (bx - box.sx() / 2);
                boxes[o + 1] = (float) by;
                boxes[o + 2] = (float) (bz - box.sz() / 2);
                boxes[o + 3] = (float) (bx + box.sx() / 2);
                boxes[o + 4] = (float) (by + box.sy());
                boxes[o + 5] = (float) (bz + box.sz() / 2);
                // How high in the deck its bottom and top are (0 underside .. 1 tower top): the colour runs with it.
                boxes[o + 6] = (float) Mth.clamp((box.y() + 2) / tall, 0.0, 1.0);
                boxes[o + 7] = (float) Mth.clamp((box.y() + box.sy() + 2) / tall, 0.0, 1.0);
                boxes[o + 8] = 0.9F + 0.2F * box.shade();
                boxes[o + 9] = a;
                boxes[o + 10] = flash;
                boxes[o + 11] = box.core() ? 1 : 0;
                // Far to near: positive floats sort as their bits do.
                order[n] = ((long) Float.floatToIntBits((float) d) << 32) | n;
                n++;
                if (box.core()) coreCount++;
            }
        }
        Arrays.sort(order, 0, n);
        hasCores = upload(true, n, coreCount);
        hasWisps = upload(false, n, n - coreCount);
        builtX = cam.x;
        builtY = cam.y;
        builtZ = cam.z;
        builtTime = time;
    }

    private static boolean upload(boolean core, int n, int count) {
        if (count <= 0) return false;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = n - 1; k >= 0; k--) {
            int o = (int) (order[k] & 0xffffffffL) * 12;
            if ((boxes[o + 11] > 0.5F) == core) box(b, o);
        }
        var mesh = b.build();
        if (mesh == null) return false;
        VertexBuffer vbo = core ? cores : wisps;
        if (vbo == null) {
            vbo = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            if (core) cores = vbo;
            else wisps = vbo;
        }
        vbo.bind();
        vbo.upload(mesh);
        VertexBuffer.unbind();
        return true;
    }

    /** One box's faces (those the camera could see), wound outward; sides run from the underside's colour to the top's. */
    private static void box(BufferBuilder b, int o) {
        float x0 = boxes[o], y0 = boxes[o + 1], z0 = boxes[o + 2], x1 = boxes[o + 3], y1 = boxes[o + 4], z1 = boxes[o + 5];
        float lo = boxes[o + 6], hi = boxes[o + 7], shade = boxes[o + 8], a = boxes[o + 9], flash = boxes[o + 10];
        float m = FACE_MARGIN;
        if (y1 < m) { // top: a touch lighter than the sides, so the deck reads from above
            float s = shade * 1.25F;
            v(b, x0, y1, z0, hi, s, a, flash * 0.3F);
            v(b, x0, y1, z1, hi, s, a, flash * 0.3F);
            v(b, x1, y1, z1, hi, s, a, flash * 0.3F);
            v(b, x1, y1, z0, hi, s, a, flash * 0.3F);
        }
        if (y0 > -m) { // underside: the brightest face, and where the inner glow shows
            float s = shade * 1.05F;
            v(b, x0, y0, z0, lo, s, a, flash);
            v(b, x1, y0, z0, lo, s, a, flash);
            v(b, x1, y0, z1, lo, s, a, flash);
            v(b, x0, y0, z1, lo, s, a, flash);
        }
        float sx = shade * 0.90F, sz = shade * 0.76F, fl = flash * 0.7F, fh = flash * 0.3F;
        if (x1 < m) {
            v(b, x1, y0, z0, lo, sx, a, fl);
            v(b, x1, y1, z0, hi, sx, a, fh);
            v(b, x1, y1, z1, hi, sx, a, fh);
            v(b, x1, y0, z1, lo, sx, a, fl);
        }
        if (x0 > -m) {
            v(b, x0, y0, z0, lo, sx, a, fl);
            v(b, x0, y0, z1, lo, sx, a, fl);
            v(b, x0, y1, z1, hi, sx, a, fh);
            v(b, x0, y1, z0, hi, sx, a, fh);
        }
        if (z1 < m) {
            v(b, x0, y0, z1, lo, sz, a, fl);
            v(b, x1, y0, z1, lo, sz, a, fl);
            v(b, x1, y1, z1, hi, sz, a, fh);
            v(b, x0, y1, z1, hi, sz, a, fh);
        }
        if (z0 > -m) {
            v(b, x0, y0, z0, lo, sz, a, fl);
            v(b, x0, y1, z0, hi, sz, a, fh);
            v(b, x1, y1, z0, hi, sz, a, fh);
            v(b, x1, y0, z0, lo, sz, a, fl);
        }
    }

    /** A vertex {@code t} of the way up the deck (0 magenta underside .. 1 dark violet top), lit by {@code glow}. */
    private static void v(BufferBuilder b, float x, float y, float z, float t, float shade, float a, float glow) {
        // Most of the change is low down: the undersides glow, the bodies above are dark.
        float k = (float) Math.sqrt(t);
        float r = (LOW[0] + (HIGH[0] - LOW[0]) * k) * shade, g = (LOW[1] + (HIGH[1] - LOW[1]) * k) * shade, bl = (LOW[2] + (HIGH[2] - LOW[2]) * k) * shade;
        r += (GLOW[0] - r) * glow;
        g += (GLOW[1] - g) * glow;
        bl += (GLOW[2] - bl) * glow;
        b.addVertex(x, y, z).setColor(Math.min(1.0F, r), Math.min(1.0F, g), Math.min(1.0F, bl), a);
    }
}
