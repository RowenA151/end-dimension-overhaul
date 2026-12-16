package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.BreathDeck;
import io.github.rowena151.endoverhaul.domain.BreathTide;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import java.util.Arrays;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The breath storm over a living domain, drawn as soft cloud at the tide's height: each storm cell is a heap of round,
 * soft-edged puffs of many sizes (a wide flat base, lumps heaped on it, a tower in a strong storm, thin puffs at the
 * fringe), lit pale violet-grey on top and dark at the base, that drift in slowly from the domain's rim toward its
 * centre on a gentle spiral ({@link BreathDeck} has the maths; the spiral's turn is capped near the centre). Thin and
 * scattered at the low tide, a heavy towering deck at the high one. The list of puffs is worked out a few times a
 * second (sorted far to near, faded with distance and at the fog's end) and glides with the drift in between; each
 * frame the puffs are drawn as sprites turned to the camera. Visible from the ground, from outside the domain and
 * from above; the particles in {@link BreathLayer} add the close-up texture.
 */
public final class BreathSky {
    private BreathSky() {}

    private static final net.minecraft.resources.ResourceLocation PUFF = io.github.rowena151.endoverhaul.EndOverhaul.id("textures/environment/storm_puff.png");
    private static double builtX = Double.NaN, builtY, builtZ, builtTime;
    private static long builtKey;
    private static final double MOVE_REBUILD = 8.0;

    /**
     * The puffs of the last build, far to near, each 12 floats: centre (relative to where the camera stood), radius,
     * base colour r g b (how high in the deck), alpha, glow, the sprite (0..3), and the world-y spread of its shading.
     */
    private static float[] puffs = new float[12 * 1024];
    private static int puffCount;

    /** Muted violet-grey: the lit tops, the dark bases, and an inner glow. */
    private static final float[] TOP = {0.70F, 0.65F, 0.78F}, BASE = {0.17F, 0.14F, 0.23F}, GLOW = {0.86F, 0.76F, 0.98F};

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BreathSky::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> builtX = Double.NaN);
    }

    /** The storm's strength now (0..1), from the tide. */
    static double strength(Level level) {
        double tide = BreathDeck.strength(DomainSync.clientTideAmplitude <= 0 ? 1.0 : BreathTide.level(level.getDayTime()), EndOverhaulConfig.deckParams());
        // A Dragon Storm (T14) heaps the deck to its full height whatever the tide.
        return Math.max(tide, WeatherClient.factor(io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM));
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
        // A Hush (T14) lifts the haze.
        double lift = 1.0 - WeatherClient.factor(io.github.rowena151.endoverhaul.weather.WeatherKind.HUSH) * EndOverhaulConfig.hushFogLift();
        return (float) (in * edge * s * lift);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (!shown(mc)) return;
        int radius = DomainSync.clientLayerRadius;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = WeatherClient.deckTime(partial); // the game's clock, quickened in a Dragon Storm (T14)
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
        if (puffCount == 0) return;
        // Between builds every puff glides with the drift where the camera is: the cells in view all move very
        // nearly that way, and a build is never more than a few ticks old.
        double[] drift = BreathDeck.drift(cam.x - cx, cam.z - cz, radius, p);
        double dt = time - builtTime;
        float ox = (float) (builtX - cam.x + drift[0] * dt), oy = (float) (builtY - cam.y), oz = (float) (builtZ - cam.z + drift[1] * dt);
        var left = e.getCamera().getLeftVector();
        var up = e.getCamera().getUpVector();
        // This stage runs with the camera's rotation already on the model-view matrix: positions are camera-relative.
        RenderSystem.enableBlend();
        // Colour blends normally; the target's alpha is left alone (Fabulous composites by it).
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PUFF);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < puffCount; i++) {
            int o = i * 12;
            float x = puffs[o] + ox, y = puffs[o + 1] + oy, z = puffs[o + 2] + oz, r = puffs[o + 3];
            // A puff the camera is in (or nearly) thins away, so a body is never a wall of sprite in the face.
            float d = (float) Math.sqrt(x * x + y * y + z * z);
            float near = Mth.clamp((d - r * 0.5F) / (r * 1.2F), 0.0F, 1.0F);
            float a = puffs[o + 7] * near;
            if (a < 0.01F) continue;
            float s = r * 1.7F; // the puff fills about the middle 60% of its sprite, its soft edge fading out past that
            int sprite = (int) puffs[o + 9];
            float u0 = (sprite & 1) * 0.5F, v0 = (sprite >> 1) * 0.5F;
            float lx = left.x() * s, ly = left.y() * s, lz = left.z() * s, ux = up.x() * s, uy = up.y() * s, uz = up.z() * s;
            corner(b, x + lx - ux, y + ly - uy, z + lz - uz, u0, v0 + 0.5F, o, y, a);
            corner(b, x - lx - ux, y - ly - uy, z - lz - uz, u0 + 0.5F, v0 + 0.5F, o, y, a);
            corner(b, x - lx + ux, y - ly + uy, z - lz + uz, u0 + 0.5F, v0, o, y, a);
            corner(b, x + lx + ux, y + ly + uy, z + lz + uz, u0, v0, o, y, a);
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /**
     * One sprite corner, shaded by where it lies in the world over or under the puff's centre: lit above, dark below
     * (so the shading stays true whichever way the camera looks), then the inner glow.
     */
    private static void corner(BufferBuilder b, float x, float y, float z, float u, float v, int o, float cy, float a) {
        float spread = puffs[o + 10];
        float t = Mth.clamp(0.5F + (y - cy) / Math.max(1.0F, spread), 0.0F, 1.0F);
        float lit = 0.86F + 0.24F * t; // gentle: the deck's own height carries most of the light, so puffs never read as balls
        float glow = puffs[o + 8];
        float r = puffs[o + 4] * lit, g = puffs[o + 5] * lit, bl = puffs[o + 6] * lit;
        r += (GLOW[0] - r) * glow;
        g += (GLOW[1] - g) * glow;
        bl += (GLOW[2] - bl) * glow;
        b.addVertex(x, y, z).setUv(u, v).setColor(Math.min(1.0F, r), Math.min(1.0F, g), Math.min(1.0F, bl), a);
    }

    private static long[] order = new long[1024];
    private static float[] scratch = new float[12 * 1024];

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
        int n = 0;
        double camR = Math.hypot(cam.x - cx, cam.z - cz), reach = limit + 120;
        int[] lanes = BreathDeck.lanes(camR, Math.atan2(cam.z - cz, cam.x - cx), reach, radius, p);
        int all = BreathDeck.cells(radius, p);
        double[] window = BreathDeck.lifeWindow(camR, reach, radius, p);
        for (int k = lanes[0]; k <= lanes[1]; k++) {
            int i = all > 0 ? k % all : k;
            double life = BreathDeck.life(seed, i, time, p);
            if (life < window[0] - 1.0E-9 || life > window[1] + 1.0E-9) continue;
            if (fast && BreathDeck.unit(BreathDeck.mix(seed, i), 9) >= fastShare) continue; // Clouds: Fast draws fewer
            BreathDeck.Cell c = BreathDeck.cell(seed, i, time, radius, strength, p);
            if (c.weight() <= 0.01) continue;
            double wx = cx + c.x() - cam.x, wz = cz + c.z() - cam.z;
            if (Math.hypot(wx, wz) > limit + 80) continue;
            // A cell gathers as it leaves the rim and is at its fullest by a third of the way in.
            double grow = Math.min(1.0, c.life() * 3.0 + 0.1) * Math.min(1.0, (radius - c.distance()) / Math.max(1, p.rimFade()) + 0.15);
            float flash = (float) BreathDeck.flash(seed, i, time, strength, flashChance);
            int j = 0;
            for (BreathDeck.Puff puff : BreathDeck.puffs(c.shape(), grow, strength)) {
                j++;
                if (fast && !puff.core()) continue;
                // Far off the thin fringe puffs are lost in the body anyway: leave them out to spend the cap near by.
                if (!puff.core() && Math.hypot(wx, wz) > limit * 0.4) continue;
                double px = wx + puff.x(), pz = wz + puff.z(), py = base + puff.y() - cam.y;
                double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
                float fade = (float) Mth.clamp((limit - d) / (limit * 0.3), 0.0, 1.0);
                float a = (float) c.weight() * fade * (puff.core() ? opacity : opacity * 0.45F);
                if (a < 0.012F) continue;
                if ((n + 1) * 12 > scratch.length) {
                    scratch = Arrays.copyOf(scratch, scratch.length * 2);
                    order = Arrays.copyOf(order, order.length * 2);
                }
                int o = n * 12;
                // How high in the deck it sits (0 underside .. 1 tower top): the colour runs from the dark base up.
                float h = (float) Math.sqrt(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0));
                float shade = 0.9F + 0.2F * puff.shade();
                scratch[o] = (float) px;
                scratch[o + 1] = (float) py;
                scratch[o + 2] = (float) pz;
                scratch[o + 3] = (float) puff.r();
                scratch[o + 4] = (BASE[0] + (TOP[0] - BASE[0]) * h) * shade;
                scratch[o + 5] = (BASE[1] + (TOP[1] - BASE[1]) * h) * shade;
                scratch[o + 6] = (BASE[2] + (TOP[2] - BASE[2]) * h) * shade;
                scratch[o + 7] = a;
                scratch[o + 8] = flash * (1.0F - h * 0.6F);
                scratch[o + 9] = (float) ((c.shape() + j) & 3);
                scratch[o + 10] = (float) (puff.r() * 2.6);
                // Far to near: positive floats sort as their bits do (negated so the farthest comes first).
                order[n] = ((long) (Integer.MAX_VALUE - Float.floatToIntBits((float) d)) << 32) | n;
                n++;
            }
        }
        Arrays.sort(order, 0, n);
        // Past the cap only the nearest are kept, and the farthest fifth of those fades out by rank, so the cut is a soft
        // falloff, never a hard ring in the sky.
        int max = Math.min(n, EndOverhaulConfig.deckMaxPuffs()), skip = n - max;
        if (puffs.length < max * 12) puffs = new float[Math.max(max * 12, puffs.length * 2)];
        int ramp = skip > 0 ? Math.max(1, max / 5) : 0;
        for (int k = 0; k < max; k++) {
            System.arraycopy(scratch, (int) (order[skip + k] & 0xffffffffL) * 12, puffs, k * 12, 12);
            if (k < ramp) puffs[k * 12 + 7] *= (k + 1) / (float) (ramp + 1);
        }
        puffCount = max;
        builtX = cam.x;
        builtY = cam.y;
        builtZ = cam.z;
        builtTime = time;
    }
}
