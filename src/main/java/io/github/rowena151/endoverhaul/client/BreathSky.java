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
    private static final net.minecraft.resources.ResourceLocation SHEET = io.github.rowena151.endoverhaul.EndOverhaul.id("textures/environment/storm_sheet.png");
    private static double builtX = Double.NaN, builtY, builtZ, builtTime, builtBase, builtStorm;
    private static long builtKey;
    private static final double MOVE_REBUILD = 8.0;

    /**
     * The puffs of the last build, far to near, each {@link #F} floats: centre (relative to where the camera stood),
     * radius, base colour r g b (how high in the deck), alpha, glow, the sprite (0..3), the world-y spread of its
     * shading, how much wider than tall it is, 1 if it stands above its cell's sheet, and a phase for its churn.
     */
    private static final int F = 14;
    private static float[] puffs = new float[F * 1024];
    private static int puffCount;
    /**
     * The cells' top sheets of the last build, far to near, each {@link #SF} floats: centre (relative to where the camera
     * stood), half-width, turn, lit top colour r g b, dark underside colour r g b, alpha.
     */
    private static final int SF = 12;
    private static float[] sheets = new float[SF * 256];
    private static int sheetCount;

    /**
     * Muted violet-grey: the lit tops, the dark bases and an inner glow, for the full storm and for calm air (T22d: the
     * new-moon calm looked like the full-moon storm). A storm is dark-based and dense; calm air thin, pale and grey.
     * Client render constants, as vanilla's cloud colour is.
     */
    private static final float[] TOP = {0.66F, 0.60F, 0.74F}, BASE = {0.10F, 0.08F, 0.15F}, GLOW = {0.86F, 0.76F, 0.98F};
    private static final float[] CALM_TOP = {0.74F, 0.72F, 0.80F}, CALM_BASE = {0.46F, 0.43F, 0.54F};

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
        if (puffCount == 0 && sheetCount == 0) return;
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
        // The sheets lie between the cells' lower puffs (the base) and their upper ones (lumps and towers poking up):
        // from above the base is drawn first, then the sheets over it, then the towers; from below the other way round.
        boolean above = cam.y > builtBase + BreathDeck.SHEET_Y;
        // A storm churns: its puffs heave and swell; calm air hardly moves.
        float churn = (float) (EndOverhaulConfig.deckChurn() * (0.15 + 0.85 * builtStorm));
        float clock = (float) (time * (0.02 + 0.03 * builtStorm));
        drawPuffs(above ? 0 : 1, ox, oy, oz, left, up, churn, clock);
        drawSheets(ox, oy, oz, above);
        drawPuffs(above ? 1 : 0, ox, oy, oz, left, up, churn, clock);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** The puffs that are (upper 1) or are not (upper 0) above their cell's sheet, far to near, turned to the camera. */
    private static void drawPuffs(int upper, float ox, float oy, float oz, org.joml.Vector3f left, org.joml.Vector3f up, float churn, float clock) {
        RenderSystem.setShaderTexture(0, PUFF);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < puffCount; i++) {
            int o = i * F;
            if ((int) puffs[o + 12] != upper) continue;
            float phase = puffs[o + 13], r0 = puffs[o + 3];
            float heave = Mth.sin(clock + phase) * churn, swell = 1.0F + 0.5F * churn * Mth.sin(clock * 1.3F + phase * 1.7F);
            float x = puffs[o] + ox, y = puffs[o + 1] + oy + heave * r0, z = puffs[o + 2] + oz, r = r0 * swell;
            // A puff the camera is in (or nearly) thins away, so a body is never a wall of sprite in the face.
            float d = (float) Math.sqrt(x * x + y * y + z * z);
            float near = Mth.clamp((d - r * 0.5F) / (r * 1.2F), 0.0F, 1.0F);
            float a = puffs[o + 7] * near;
            if (a < 0.01F) continue;
            // The puff fills about the middle 60% of its sprite, its soft edge fading out past that; wider than tall by its stretch.
            float st = puffs[o + 11], sw = r * 1.7F * (float) Math.sqrt(st), sh = r * 1.7F / (float) Math.sqrt(st);
            int sprite = (int) puffs[o + 9];
            float u0 = (sprite & 1) * 0.5F, v0 = (sprite >> 1) * 0.5F;
            float lx = left.x() * sw, ly = left.y() * sw, lz = left.z() * sw, ux = up.x() * sh, uy = up.y() * sh, uz = up.z() * sh;
            corner(b, x + lx - ux, y + ly - uy, z + lz - uz, u0, v0 + 0.5F, o, y, a);
            corner(b, x - lx - ux, y - ly - uy, z - lz - uz, u0 + 0.5F, v0 + 0.5F, o, y, a);
            corner(b, x - lx + ux, y - ly + uy, z - lz + uz, u0 + 0.5F, v0, o, y, a);
            corner(b, x + lx + ux, y + ly + uy, z + lz + uz, u0, v0, o, y, a);
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }

    /** The cells' top sheets: flat, lying level in the world, lit on top and dark beneath, far to near. */
    private static void drawSheets(float ox, float oy, float oz, boolean above) {
        if (sheetCount == 0) return;
        RenderSystem.setShaderTexture(0, SHEET);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < sheetCount; i++) {
            int o = i * SF;
            float x = sheets[o] + ox, y = sheets[o + 1] + oy, z = sheets[o + 2] + oz, h = sheets[o + 3], turn = sheets[o + 4];
            float cr = above ? sheets[o + 5] : sheets[o + 8], cg = above ? sheets[o + 6] : sheets[o + 9], cb = above ? sheets[o + 7] : sheets[o + 10];
            // Seen edge-on a sheet would be a hard line: it fades as the eye nears its level.
            float level = Mth.clamp(Math.abs(y) / Math.max(4.0F, h * 0.12F), 0.0F, 1.0F);
            float a = sheets[o + 11] * level;
            if (a < 0.01F) continue;
            float c = Mth.cos(turn) * h, sn = Mth.sin(turn) * h;
            b.addVertex(x - c + sn, y, z - sn - c).setUv(0, 0).setColor(cr, cg, cb, a);
            b.addVertex(x + c + sn, y, z + sn - c).setUv(1, 0).setColor(cr, cg, cb, a);
            b.addVertex(x + c - sn, y, z + sn + c).setUv(1, 1).setColor(cr, cg, cb, a);
            b.addVertex(x - c - sn, y, z - sn + c).setUv(0, 1).setColor(cr, cg, cb, a);
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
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
    private static float[] scratch = new float[F * 1024];
    private static long[] sheetOrder = new long[256];
    private static float[] sheetScratch = new float[SF * 256];

    private static void build(Minecraft mc, Vec3 cam, double time, double cx, double cz, int radius, float view, boolean fast, BreathDeck.Params p) {
        double strength = strength(mc.level);
        double base = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        long seed = BreathDeck.mix(DomainSync.clientLayerX, DomainSync.clientLayerZ);
        double fastShare = EndOverhaulConfig.deckFastShare();
        // How stormy, 0 (the calm floor) .. 1 (full storm): sets the colours, the density and the churn.
        float storm = (float) Mth.clamp((strength - p.calm()) / Math.max(0.05, 1 - p.calm()), 0.0, 1.0);
        float[] top = new float[3], bottom = new float[3];
        for (int c = 0; c < 3; c++) {
            top[c] = CALM_TOP[c] + (TOP[c] - CALM_TOP[c]) * storm;
            bottom[c] = CALM_BASE[c] + (BASE[c] - CALM_BASE[c]) * storm;
        }
        // Only a close fog (a grove's haze, a storm's) pulls the deck in; the End's ordinary fog does not, so the deck
        // reads across the sky like vanilla's clouds and fades softly with distance instead.
        float fogEnd = RenderSystem.getShaderFogEnd();
        float limit = fogEnd < EndOverhaulConfig.deckFogNear() ? Math.min(view, Math.max(48.0F, fogEnd * 1.5F)) : view;
        float opacity = (float) (EndOverhaulConfig.deckOpacity() * (EndOverhaulConfig.deckCalmOpacity() + (1 - EndOverhaulConfig.deckCalmOpacity()) * storm));
        float sheetOpacity = (float) EndOverhaulConfig.deckSheetOpacity();
        double flashChance = EndOverhaulConfig.deckFlashChance();
        double tall = thickness(strength), towerShare = EndOverhaulConfig.deckTowerShare();
        boolean camAbove = cam.y > base + BreathDeck.SHEET_Y;
        int n = 0, ns = 0;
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
            if (sheetOpacity > 0)
                for (BreathDeck.Sheet sh : BreathDeck.sheets(c.shape(), grow, strength)) {
                    double px = wx + sh.x(), pz = wz + sh.z(), py = base + sh.y() - cam.y;
                    double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
                    float fade = (float) Mth.clamp((limit - d) / (limit * 0.3), 0.0, 1.0);
                    float a = (float) (c.weight() * sh.density()) * fade * sheetOpacity * opacity;
                    if (a < 0.012F) continue;
                    if ((ns + 1) * SF > sheetScratch.length) {
                        sheetScratch = Arrays.copyOf(sheetScratch, sheetScratch.length * 2);
                        sheetOrder = Arrays.copyOf(sheetOrder, sheetOrder.length * 2);
                    }
                    int o = ns * SF;
                    sheetScratch[o] = (float) px;
                    sheetScratch[o + 1] = (float) py;
                    sheetScratch[o + 2] = (float) pz;
                    sheetScratch[o + 3] = (float) sh.half();
                    sheetScratch[o + 4] = (float) sh.turn();
                    // Its top lit a little under the tower tops; its underside the deck's dark base.
                    for (int q = 0; q < 3; q++) {
                        sheetScratch[o + 5 + q] = bottom[q] + (top[q] - bottom[q]) * 0.8F;
                        sheetScratch[o + 8 + q] = bottom[q];
                    }
                    sheetScratch[o + 11] = a;
                    sheetOrder[ns] = ((long) (Integer.MAX_VALUE - Float.floatToIntBits((float) d)) << 32) | ns;
                    ns++;
                }
            int j = 0;
            for (BreathDeck.Puff puff : BreathDeck.puffs(c.shape(), grow, strength, towerShare)) {
                j++;
                if (fast && !puff.core()) continue;
                // Far off the thin fringe puffs are lost in the body anyway: leave them out to spend the cap near by.
                if (!puff.core() && Math.hypot(wx, wz) > limit * 0.4) continue;
                double px = wx + puff.x(), pz = wz + puff.z(), py = base + puff.y() - cam.y;
                double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
                float fade = (float) Mth.clamp((limit - d) / (limit * 0.3), 0.0, 1.0);
                float a = (float) c.weight() * fade * (puff.core() ? opacity : opacity * 0.45F);
                if (a < 0.012F) continue;
                if ((n + 1) * F > scratch.length) {
                    scratch = Arrays.copyOf(scratch, scratch.length * 2);
                    order = Arrays.copyOf(order, order.length * 2);
                }
                int o = n * F;
                // How high in the deck it sits (0 underside .. 1 tower top): the colour runs from the dark base up.
                // A storm's base is dark well up into the body; calm air's lightens quickly (pale, thin).
                float h = (float) Math.pow(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0), 0.5 + 0.7 * storm);
                // A tower standing out of the deck catches the light, seen from above: at least as lit as the deck's top.
                if (puff.upper() && camAbove) h = 0.75F + 0.25F * (float) Math.sqrt(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0));
                float shade = 0.9F + 0.2F * puff.shade();
                scratch[o] = (float) px;
                scratch[o + 1] = (float) py;
                scratch[o + 2] = (float) pz;
                scratch[o + 3] = (float) puff.r();
                scratch[o + 4] = (bottom[0] + (top[0] - bottom[0]) * h) * shade;
                scratch[o + 5] = (bottom[1] + (top[1] - bottom[1]) * h) * shade;
                scratch[o + 6] = (bottom[2] + (top[2] - bottom[2]) * h) * shade;
                scratch[o + 7] = a;
                scratch[o + 8] = flash * (1.0F - h * 0.6F);
                scratch[o + 9] = (float) ((c.shape() + j) & 3);
                scratch[o + 10] = (float) (puff.r() * 2.6);
                scratch[o + 11] = (float) puff.stretch();
                scratch[o + 12] = puff.upper() ? 1 : 0;
                scratch[o + 13] = (float) (puff.shade() * Math.PI * 2 + j);
                // Far to near: positive floats sort as their bits do (negated so the farthest comes first).
                order[n] = ((long) (Integer.MAX_VALUE - Float.floatToIntBits((float) d)) << 32) | n;
                n++;
            }
        }
        Arrays.sort(order, 0, n);
        // Past the cap only the nearest are kept, and the farthest fifth of those fades out by rank, so the cut is a soft
        // falloff, never a hard ring in the sky.
        int max = Math.min(n, EndOverhaulConfig.deckMaxPuffs()), skip = n - max;
        if (puffs.length < max * F) puffs = new float[Math.max(max * F, puffs.length * 2)];
        int ramp = skip > 0 ? Math.max(1, max / 5) : 0;
        for (int k = 0; k < max; k++) {
            System.arraycopy(scratch, (int) (order[skip + k] & 0xffffffffL) * F, puffs, k * F, F);
            if (k < ramp) puffs[k * F + 7] *= (k + 1) / (float) (ramp + 1);
        }
        puffCount = max;
        Arrays.sort(sheetOrder, 0, ns);
        if (sheets.length < ns * SF) sheets = new float[Math.max(ns * SF, sheets.length * 2)];
        for (int k = 0; k < ns; k++) System.arraycopy(sheetScratch, (int) (sheetOrder[k] & 0xffffffffL) * SF, sheets, k * SF, SF);
        sheetCount = ns;
        builtX = cam.x;
        builtY = cam.y;
        builtZ = cam.z;
        builtTime = time;
        builtBase = base;
        builtStorm = storm;
    }
}
