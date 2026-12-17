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
import io.github.rowena151.endoverhaul.domain.StormWall;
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
 * The breath storm over a living domain, drawn as soft cloud at the tide's height: each storm cell is a heap of
 * puffs of many sizes (a wide flat base, lumps heaped on it, a tower in a strong storm, thin puffs at the
 * fringe), lit pale violet-grey on top and dark at the base, that drift in slowly from the domain's rim toward its
 * centre on a gentle spiral ({@link BreathDeck} has the maths; the spiral's turn is capped near the centre). Thin and
 * scattered at the low tide, a heavy towering deck at the high one. The list of puffs is worked out a few times a
 * second (sorted far to near, faded with distance and at the fog's end) and glides with the drift in between; each
 * frame they are drawn as sprites turned to the camera. Visible from the ground, from outside the domain and
 * from above; the particles in {@link BreathLayer} add the close-up texture.
 *
 * <p>Rowen (2026-12-17) wanted the vanilla-plus look of layered blocky clouds rather than smooth round puffs: every
 * puff, top sheet and far wall mass is drawn as a scatter of soft-edged square sprites ("chips", {@link #chips}), each
 * see-through, a little turned and a little brighter or darker than its neighbours. Where many overlap the cloud is
 * dense; at the edges a few loose squares show, so a body keeps vanilla's square shapes but softened and layered.
 */
public final class BreathSky {
    private BreathSky() {}

    private static final net.minecraft.resources.ResourceLocation PUFF = io.github.rowena151.endoverhaul.EndOverhaul.id("textures/environment/storm_puff.png");
    private static double builtX = Double.NaN, builtY, builtZ, builtTime, builtStorm;
    private static boolean builtAbove;
    private static long builtKey;
    private static final double MOVE_REBUILD = 8.0;

    /**
     * The quads of the last build, each {@link #F} floats, in draw order: cells far to near, and within a cell its
     * layers in the order the camera needs (from above: base, top sheet, towers; from below the reverse). A puff:
     * centre (relative to where the camera stood), radius, base colour r g b (how high in the deck), alpha, glow, the
     * sprite (0..3), the world-y spread of its shading, how much wider than tall it is, its kind ({@link #LOWER} or
     * {@link #UPPER}) and a phase for its churn. A sheet: centre, half-width, colour r g b (its lit top or dark
     * underside, whichever the camera sees), alpha, turn, kind {@link #SHEET_KIND}. Last, for a far wall mass, how far
     * it was pulled in toward the camera ({@link #wall}; 0 for the deck's own puffs and sheets), then a chip's turn
     * on the screen (radians).
     */
    private static final int F = 16;
    private static final float LOWER = 0, UPPER = 1, SHEET_KIND = 2;
    private static float[] puffs = new float[F * 1024];
    private static int puffCount;

    /**
     * Muted violet-grey: the lit tops, the dark bases and an inner glow, for the full storm and for calm air (T22d: the
     * new-moon calm looked like the full-moon storm). A storm is dark-based and dense; calm air thin, pale and grey.
     * Client render constants, as vanilla's cloud colour is.
     */
    private static final float[] TOP = {0.66F, 0.60F, 0.74F}, BASE = {0.10F, 0.08F, 0.15F}, GLOW = {0.86F, 0.76F, 0.98F};
    /** How much of the deck's lit top the far wall's highest heaps reach: the wall reads as a dark bank, lit only at its crown. */
    private static final float WALL_LIGHT = 0.9F;
    private static final float[] CALM_TOP = {0.74F, 0.72F, 0.80F}, CALM_BASE = {0.46F, 0.43F, 0.54F};

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BreathSky::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> builtX = Double.NaN);
    }

    /** The storm's strength now (0..1), from the tide. */
    static double strength(Level level) {
        double tide = BreathDeck.strength(DomainSync.clientTideAmplitude <= 0 ? 1.0 : BreathTide.level(level.getDayTime()), EndOverhaulConfig.deckParams());
        // A Dragon Storm (T14) heaps the deck to its full height whatever the tide.
        return Math.max(tide, WeatherClient.stormSky());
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
        double wallReach = EndOverhaulConfig.deckWallOpacity() > 0 ? EndOverhaulConfig.deckWallParams().reach() : 0;
        if (Math.hypot(cam.x - cx, cam.z - cz) > radius + Math.max(view, wallReach)) return;
        BreathDeck.Params p = EndOverhaulConfig.deckParams();
        boolean fast = mc.options.getCloudsType() == CloudStatus.FAST;
        long key = ((long) DomainSync.clientLayerX * 31 + DomainSync.clientLayerZ) * 31 + radius * 7L + (fast ? 1 : 0) + Float.floatToIntBits(view);
        // Crossing the deck's sheet level flips each cell's layer order: rebuild then too.
        boolean above = cam.y > BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude) + BreathDeck.SHEET_Y;
        if (Double.isNaN(builtX) || key != builtKey || time - builtTime >= EndOverhaulConfig.deckRebuildTicks() || time < builtTime
                || cam.distanceToSqr(builtX, builtY, builtZ) > MOVE_REBUILD * MOVE_REBUILD || above != builtAbove) {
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
        // A storm churns: its puffs heave and swell; calm air hardly moves. Two phases at fixed rates, each wrapped to a
        // whole turn in double first, so they stay smooth however old the world is.
        float churn = (float) (EndOverhaulConfig.deckChurn() * (0.15 + 0.85 * builtStorm));
        float heavePhase = (float) ((time * 0.04) % (Math.PI * 2)), swellPhase = (float) ((time * 0.052) % (Math.PI * 2));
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
        // A far wall mass is fixed in the world (no drift) and was pulled in toward the camera: it moves with the camera
        // only by its pull, so it keeps its true bearing between builds instead of swimming like something near.
        float mx = (float) (builtX - cam.x), my = (float) (builtY - cam.y), mz = (float) (builtZ - cam.z);
        for (int i = 0; i < puffCount; i++) {
            int o = i * F;
            float pull = puffs[o + 14];
            if (puffs[o + 12] == SHEET_KIND) sheet(b, o, ox, oy, oz);
            else if (pull > 0) puff(b, o, mx * pull, my * pull, mz * pull, left, up, churn, heavePhase, swellPhase);
            else puff(b, o, ox, oy, oz, left, up, churn, heavePhase, swellPhase);
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** A chip's quad is this much wider than its square (the texture's soft edge lies past the square's half-width). */
    private static final float CHIP_FILL = 1.2F;

    /** One chip, a soft square sprite turned to the camera (the atlas's left half: four sprites, 2x2). */
    private static void puff(BufferBuilder b, int o, float ox, float oy, float oz, org.joml.Vector3f left, org.joml.Vector3f up, float churn, float heavePhase,
            float swellPhase) {
        float phase = puffs[o + 13], r0 = puffs[o + 3];
        float heave = Mth.sin(heavePhase + phase) * churn, swell = 1.0F + 0.5F * churn * Mth.sin(swellPhase + phase * 1.7F);
        float x = puffs[o] + ox, y = puffs[o + 1] + oy + heave * r0, z = puffs[o + 2] + oz, r = r0 * swell;
        // A puff the camera is in (or nearly) thins away, so a body is never a wall of sprite in the face.
        float d = (float) Math.sqrt(x * x + y * y + z * z);
        float near = Mth.clamp((d - r * 0.5F) / (r * 1.2F), 0.0F, 1.0F);
        float a = puffs[o + 7] * near;
        if (a < 0.01F) return;
        // A chip's square fills the middle of its sprite, its soft edge fading out past that; wider than tall by its
        // stretch, and turned on the screen by its roll.
        float st = puffs[o + 11], sw = r * CHIP_FILL * (float) Math.sqrt(st), sh = r * CHIP_FILL / (float) Math.sqrt(st);
        int sprite = (int) puffs[o + 9];
        float u0 = (sprite & 1) * 0.25F, v0 = (sprite >> 1) * 0.5F;
        float rc = Mth.cos(puffs[o + 15]), rs = Mth.sin(puffs[o + 15]);
        float ax = left.x() * rc + up.x() * rs, ay = left.y() * rc + up.y() * rs, az = left.z() * rc + up.z() * rs;
        float bx = up.x() * rc - left.x() * rs, by = up.y() * rc - left.y() * rs, bz = up.z() * rc - left.z() * rs;
        float lx = ax * sw, ly = ay * sw, lz = az * sw, ux = bx * sh, uy = by * sh, uz = bz * sh;
        corner(b, x + lx - ux, y + ly - uy, z + lz - uz, u0, v0 + 0.5F, o, y, a);
        corner(b, x - lx - ux, y - ly - uy, z - lz - uz, u0 + 0.25F, v0 + 0.5F, o, y, a);
        corner(b, x - lx + ux, y - ly + uy, z - lz + uz, u0 + 0.25F, v0, o, y, a);
        corner(b, x + lx + ux, y + ly + uy, z + lz + uz, u0, v0, o, y, a);
    }

    /** One flat chip of a cell's top sheet, lying level in the world (the atlas's right half). */
    private static void sheet(BufferBuilder b, int o, float ox, float oy, float oz) {
        float x = puffs[o] + ox, y = puffs[o + 1] + oy, z = puffs[o + 2] + oz, h = puffs[o + 3] * CHIP_FILL, turn = puffs[o + 8];
        float cr = puffs[o + 4], cg = puffs[o + 5], cb = puffs[o + 6];
        // Seen edge-on a sheet would be a hard line: it fades as the eye nears its level.
        float level = Mth.clamp(Math.abs(y) / Math.max(4.0F, h * 0.12F), 0.0F, 1.0F);
        float a = puffs[o + 7] * level;
        if (a < 0.01F) return;
        float c = Mth.cos(turn) * h, sn = Mth.sin(turn) * h;
        b.addVertex(x - c + sn, y, z - sn - c).setUv(0.5F, 0).setColor(cr, cg, cb, a);
        b.addVertex(x + c + sn, y, z + sn - c).setUv(1, 0).setColor(cr, cg, cb, a);
        b.addVertex(x + c - sn, y, z + sn + c).setUv(1, 1).setColor(cr, cg, cb, a);
        b.addVertex(x - c - sn, y, z - sn + c).setUv(0.5F, 1).setColor(cr, cg, cb, a);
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

    /**
     * The storm's far wall ({@link StormWall}): from a domain's edge or outside it, the storm past {@code limit} as big
     * dark masses heaped toward the heart, added to the build's list (one more batch of the same sprites, so no extra
     * draw call). A mass farther than the deck's drawing distance is pulled in to it along its line of sight and drawn
     * smaller to match (the sprites have no fog and the far plane is near); it looms a little larger than its true size
     * by {@code deckWallLoom}, and fades toward the sky's colour with distance. Returns the new entry count.
     */
    private static int wall(Minecraft mc, Vec3 cam, double time, double cx, double cz, int radius, float limit, double base, float[] top, float[] bottom,
            float opacity, double strength, long seed, float fogEnd, BreathDeck.Params p, int n) {
        float wallOpacity = (float) EndOverhaulConfig.deckWallOpacity();
        if (wallOpacity <= 0) return n;
        StormWall.Params wp = EndOverhaulConfig.deckWallParams();
        double camX = cam.x - cx, camZ = cam.z - cz;
        float presence = (float) StormWall.presence(Math.hypot(camX, camZ), radius, wp);
        // A close fog (in a grove's haze or the storm's own) hides the far storm: the sprites are drawn without fog.
        float fogNear = EndOverhaulConfig.deckFogNear();
        float clear = fogNear <= 0 ? 1.0F : Mth.clamp((fogEnd - fogNear * 0.6F) / (fogNear * 0.4F), 0.0F, 1.0F);
        float show = presence * clear * wallOpacity * opacity;
        if (show < 0.01F) return n;
        float shell = Math.min(limit, mc.gameRenderer.getDepthFar() * 0.8F);
        float loom = (float) EndOverhaulConfig.deckWallLoom(), haze = (float) EndOverhaulConfig.deckWallHaze();
        float[] fog = RenderSystem.getShaderFogColor();
        double flashChance = EndOverhaulConfig.deckWallFlashChance();
        double start = limit * 0.55;
        for (StormWall.Mass m : StormWall.masses(seed, camX, camZ, radius, start, strength, p.rimFade(), wp)) {
            if (n >= INDEX - 32) break;
            double vx = m.x() - camX, vy = base + m.y() - cam.y, vz = m.z() - camZ;
            double d = Math.sqrt(vx * vx + vy * vy + vz * vz);
            // Grows in where the near cells thin out, so the two never leave a gap or a seam.
            float a = show * (float) m.weight() * Mth.clamp((float) ((d - start) / (limit * 0.3)), 0.0F, 1.0F);
            if (a < 0.012F) continue;
            float k = d > shell ? (float) (shell / d) : 1.0F, scale = (float) Math.pow(k, 1.0F - loom);
            float far = (float) Mth.clamp(d / wp.reach(), 0.0, 1.0);
            float h = (float) m.rise(), mist = haze * far * far * (3 - 2 * far);
            float glow = (float) StormWall.flash(m.group(), time, strength, flashChance) * (1.0F - 0.4F * h);
            float[] pr = proto;
            pr[0] = (float) vx * k;
            pr[1] = (float) vy * k;
            pr[2] = (float) vz * k;
            pr[3] = (float) m.r() * scale;
            for (int q = 0; q < 3; q++) {
                float c = bottom[q] + (top[q] - bottom[q]) * h * WALL_LIGHT;
                pr[4 + q] = c + (fog[q] - c) * mist;
            }
            pr[7] = a;
            pr[8] = glow;
            pr[11] = (float) m.stretch();
            pr[12] = m.heap() ? UPPER : LOWER;
            pr[14] = k;
            pr[13] = (float) (BreathDeck.unit(m.seed(), 13) * Math.PI * 2);
            // Sorted with the cells by its true distance (so it is always drawn behind the deck in front of it); a
            // heap after the bank's foot under it.
            long key = (long) (Integer.MAX_VALUE - Float.floatToIntBits((float) d)) << 32;
            n = chips(n, m.seed(), d, limit, false, key | ((m.heap() ? 2L : 0L) << 30), 0, false);
        }
        return n;
    }

    /** The chip settings, read once per build. */
    private static double chipSize = 12, chipDensity = 1.3, chipOpacity = 0.7, chipTilt;

    /** The body being broken into chips: filled in as one puff would be, then {@link #chips} scatters it. */
    private static final float[] proto = new float[F];

    /**
     * Breaks one cloud body ({@link #proto}: centre, radius, colour, alpha and the rest as for one puff) into chips, as
     * entries from {@code n}: soft square sprites scattered through the body's volume (wider than tall by its
     * stretch), each turned a little on the screen, a little lighter at the top and varied in shade, and only partly
     * opaque, so a body is dense where many overlap and loose and see-through at its edge. Past half the drawing
     * distance (and with Clouds: Fast) fewer, bigger chips stand for the same body. Positions come from {@code seed},
     * so a body keeps its chips from build to build. Each chip's sort key is {@code keyHi} with the index, and with
     * {@code withNear} also its own distance within the cell (a quarter block steps, 256 blocks either side of
     * {@code cellD}). Returns the new entry count.
     */
    private static int chips(int n, long seed, double d, float limit, boolean fast, long keyHi, float cellD, boolean withNear) {
        double r = proto[3], st = Math.max(0.2, proto[11]);
        double hs = Math.max(chipSize * 0.5, r * 0.35);
        int all = Mth.clamp((int) Math.round(chipDensity * r * r * st / (hs * hs)), 1, 12), keep = all;
        if (d > limit * 0.5) keep = Math.max(1, Math.round(all * 0.4F));
        if (fast) keep = Math.max(1, keep / 2);
        if (keep < all) hs = Math.min(r * 1.1, hs * Math.sqrt((double) all / keep));
        double rh = Math.max(0, r * Math.sqrt(st) * 0.8 - hs * 0.4), rv = r / Math.sqrt(st) * 0.45;
        float a = proto[7] * (float) (keep == 1 ? Math.max(chipOpacity, 0.85) : chipOpacity);
        for (int j = 0; j < keep; j++) {
            if (n >= INDEX - 2) return n;
            long cs = BreathDeck.mix(seed, j);
            double turn = BreathDeck.unit(cs, 1) * Math.PI * 2, out = Math.sqrt(BreathDeck.unit(cs, 2)) * rh;
            double dy = (BreathDeck.unit(cs, 3) * 2 - 1) * rv;
            int o = room(n);
            System.arraycopy(proto, 0, scratch, o, F);
            scratch[o] += (float) (Math.cos(turn) * out);
            scratch[o + 1] += (float) dy;
            scratch[o + 2] += (float) (Math.sin(turn) * out);
            scratch[o + 3] = (float) (hs * (0.8 + 0.4 * BreathDeck.unit(cs, 4)));
            // Lighter toward the body's top, and each chip a shade apart from its neighbours, as layered cloud is.
            float lit = (float) ((1 + 0.12 * (rv > 0 ? dy / rv : 0)) * (0.93 + 0.14 * BreathDeck.unit(cs, 5)));
            for (int q = 0; q < 3; q++) scratch[o + 4 + q] = Math.min(1.0F, proto[4 + q] * lit);
            scratch[o + 7] = a;
            scratch[o + 9] = (int) (BreathDeck.unit(cs, 6) * 4) & 3;
            scratch[o + 10] = scratch[o + 3] * 2.6F;
            scratch[o + 11] = (float) (1.0 + 0.35 * BreathDeck.unit(cs, 7));
            scratch[o + 13] = proto[13] + j * 1.3F;
            scratch[o + 15] = (float) ((BreathDeck.unit(cs, 8) * 2 - 1) * chipTilt);
            long key = keyHi;
            if (withNear) {
                float x = scratch[o], y = scratch[o + 1], z = scratch[o + 2];
                double cd = Math.sqrt(x * x + z * z + y * y * 0.25);
                key |= Math.max(0, Math.min(1023, 1023 - (long) ((cd - cellD + 128) * 4))) << 20;
            }
            order[n] = key | n;
            n++;
        }
        return n;
    }

    /**
     * A cell's top sheet as flat chips lying level in the world: a jittered grid of soft squares, each at its own
     * turn, thinning toward the sheet's ragged edge (far off, half as many and twice the size). Returns the new
     * entry count.
     */
    private static int sheetChips(int n, long seed, double px, double py, double pz, double half, double turn, float[] col, float a, double d, float limit,
            boolean fast, long key) {
        double tc = Math.cos(turn), ts = Math.sin(turn);
        double size = chipSize * 0.8;
        if (d > limit * 0.5 || fast) size *= 2;
        double step = size * 2.0;
        int k = Math.max(1, (int) Math.ceil(half / step));
        float chipA = a * (float) chipOpacity * 0.85F;
        for (int gx = -k; gx <= k; gx++)
            for (int gz = -k; gz <= k; gz++) {
                long cs = BreathDeck.mix(seed, (gx + 64) * 131 + gz + 64);
                double gx0 = (gx + (BreathDeck.unit(cs, 1) - 0.5) * 0.7) * step, gz0 = (gz + (BreathDeck.unit(cs, 2) - 0.5) * 0.7) * step;
                double edge = Mth.clamp((half * (0.85 + 0.25 * BreathDeck.unit(cs, 3)) - Math.hypot(gx0, gz0)) / (half * 0.35), 0.0, 1.0);
                // The grid turns with the sheet, so the deck never lines up with the world's axes.
                double x = gx0 * tc - gz0 * ts, z = gx0 * ts + gz0 * tc;
                if (edge <= 0.02) continue;
                if (n >= INDEX - 2) return n;
                int o = room(n);
                scratch[o] = (float) (px + x);
                scratch[o + 1] = (float) (py + (BreathDeck.unit(cs, 4) - 0.5) * 1.5);
                scratch[o + 2] = (float) (pz + z);
                scratch[o + 3] = (float) (size * (0.85 + 0.3 * BreathDeck.unit(cs, 5)));
                float lit = (float) (0.94 + 0.12 * BreathDeck.unit(cs, 6));
                for (int q = 0; q < 3; q++) scratch[o + 4 + q] = Math.min(1.0F, col[q] * lit);
                scratch[o + 7] = chipA * (float) edge;
                scratch[o + 8] = (float) (BreathDeck.unit(cs, 7) * Math.PI * 2);
                scratch[o + 12] = SHEET_KIND;
                scratch[o + 14] = 0;
                scratch[o + 15] = 0;
                order[n] = key | n;
                n++;
            }
        return n;
    }

    /** Sort keys: the cell's distance (high 32 bits), the layer (2 bits), the puff's distance in its cell (10 bits), the index (20 bits). */
    private static long[] order = new long[1024];
    private static float[] scratch = new float[F * 1024];
    private static final long INDEX = (1L << 20) - 1;

    /** The scratch offset for entry {@code n}, growing the arrays when full (and never past what the index bits hold). */
    private static int room(int n) {
        if ((n + 1) * F > scratch.length) {
            scratch = Arrays.copyOf(scratch, scratch.length * 2);
            order = Arrays.copyOf(order, order.length * 2);
        }
        return n * F;
    }

    private static void build(Minecraft mc, Vec3 cam, double time, double cx, double cz, int radius, float view, boolean fast, BreathDeck.Params p) {
        chipSize = EndOverhaulConfig.deckChipSize();
        chipDensity = EndOverhaulConfig.deckChipDensity();
        chipOpacity = EndOverhaulConfig.deckChipOpacity();
        chipTilt = Math.toRadians(EndOverhaulConfig.deckChipTilt());
        double strength = strength(mc.level);
        double base = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        long seed = BreathDeck.mix(DomainSync.clientLayerX, DomainSync.clientLayerZ);
        double fastShare = EndOverhaulConfig.deckFastShare();
        // How stormy, 0 (the calm floor) .. 1 (full storm): sets the colours, the density and the churn. With no tide
        // to speak of (deckCalm at or near 1) the sky is simply as stormy as its strength.
        double span = 1 - p.calm();
        float storm = (float) (span < 0.05 ? strength : Mth.clamp((strength - p.calm()) / span, 0.0, 1.0));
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
        // Each cell's layers in the order the camera needs: from above base, sheet, towers; from below the reverse.
        int lowerRank = camAbove ? 0 : 2, upperRank = camAbove ? 2 : 0;
        // A sheet from above is its top, lit a little under the tower tops; from below the deck's dark base.
        float[] sheetColour = new float[3];
        for (int q = 0; q < 3; q++) sheetColour[q] = camAbove ? bottom[q] + (top[q] - bottom[q]) * 0.8F : bottom[q];
        int n = 0;
        double camR = Math.hypot(cam.x - cx, cam.z - cz), reach = limit + 120;
        int[] lanes = BreathDeck.lanes(camR, Math.atan2(cam.z - cz, cam.x - cx), reach, radius, p);
        int all = BreathDeck.cells(radius, p);
        double[] window = BreathDeck.lifeWindow(camR, reach, radius, p);
        for (int k = lanes[0]; k <= lanes[1] && n < INDEX - 1024; k++) { // a cell adds at most a few hundred chips
            int i = all > 0 ? k % all : k;
            double life = BreathDeck.life(seed, i, time, p);
            if (life < window[0] - 1.0E-9 || life > window[1] + 1.0E-9) continue;
            if (fast && BreathDeck.unit(BreathDeck.mix(seed, i), 9) >= fastShare) continue; // Clouds: Fast draws fewer
            BreathDeck.Cell c = BreathDeck.cell(seed, i, time, radius, strength, p);
            if (c.weight() <= 0.01) continue;
            double wx = cx + c.x() - cam.x, wz = cz + c.z() - cam.z;
            if (Math.hypot(wx, wz) > limit + 80) continue;
            // Cells sort far to near by their centre; a cell's own quads keep its layer order.
            float cellD = (float) Math.sqrt(wx * wx + wz * wz + (base - cam.y) * (base - cam.y) * 0.25);
            long cellKey = (long) (Integer.MAX_VALUE - Float.floatToIntBits(cellD)) << 32;
            // A cell gathers as it leaves the rim and is at its fullest by a third of the way in.
            double grow = Math.min(1.0, c.life() * 3.0 + 0.1) * Math.min(1.0, (radius - c.distance()) / Math.max(1, p.rimFade()) + 0.15);
            float flash = (float) BreathDeck.flash(seed, i, time, strength, flashChance);
            int sheetNo = 0;
            if (sheetOpacity > 0)
                for (BreathDeck.Sheet sh : BreathDeck.sheets(c.shape(), grow, strength)) {
                    sheetNo++;
                    double px = wx + sh.x(), pz = wz + sh.z(), py = base + sh.y() - cam.y;
                    double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
                    float fade = (float) Mth.clamp((limit - d) / (limit * 0.3), 0.0, 1.0);
                    float a = (float) (c.weight() * sh.density()) * fade * sheetOpacity * opacity;
                    if (a < 0.012F) continue;
                    // the sheet: the middle layer
                    n = sheetChips(n, BreathDeck.mix(BreathDeck.mix(seed, i), 900 + sheetNo), px, py, pz, sh.half(), sh.turn(), sheetColour, a, d, limit, fast,
                            cellKey | (1L << 30));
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
                float[] pr = proto;
                // How high in the deck it sits (0 underside .. 1 tower top): the colour runs from the dark base up.
                // A storm's base is dark well up into the body; calm air's lightens quickly (pale, thin).
                float h = (float) Math.pow(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0), 0.5 + 0.7 * storm);
                // A tower standing out of the deck catches the light, seen from above: at least as lit as the deck's top.
                if (puff.upper() && camAbove) h = 0.75F + 0.25F * (float) Math.sqrt(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0));
                float shade = 0.9F + 0.2F * puff.shade();
                pr[0] = (float) px;
                pr[1] = (float) py;
                pr[2] = (float) pz;
                pr[3] = (float) puff.r();
                pr[4] = (bottom[0] + (top[0] - bottom[0]) * h) * shade;
                pr[5] = (bottom[1] + (top[1] - bottom[1]) * h) * shade;
                pr[6] = (bottom[2] + (top[2] - bottom[2]) * h) * shade;
                pr[7] = a;
                pr[8] = flash * (1.0F - h * 0.6F);
                pr[11] = (float) puff.stretch();
                pr[12] = puff.upper() ? UPPER : LOWER;
                pr[14] = 0;
                pr[13] = (float) (puff.shade() * Math.PI * 2 + j);
                // Within the cell: its layer, then far to near by each chip's own distance (see chips).
                long rank = puff.upper() ? upperRank : lowerRank;
                // Seeded by the puff's own shade (fixed for the puff whatever else the cell adds), not its place in the list.
                n = chips(n, BreathDeck.mix(BreathDeck.mix(seed, i), Float.floatToIntBits(puff.shade())), d, limit, fast, cellKey | (rank << 30), cellD, true);
            }
        }
        n = wall(mc, cam, time, cx, cz, radius, limit, base, top, bottom, opacity, strength, seed, fogEnd, p, n);
        Arrays.sort(order, 0, n);
        // Past the cap only the nearest are kept, and the farthest fifth of those fades out by rank, so the cut is a soft
        // falloff, never a hard ring in the sky. The far wall has its own share of the cap (at most half), so a crowded
        // deck never cuts it away: it is all far, and would go first.
        int cap = EndOverhaulConfig.deckMaxPuffs(), wallN = 0;
        for (int k = 0; k < n; k++) if (scratch[(int) (order[k] & INDEX) * F + 14] > 0) wallN++;
        int wallKeep = Math.min(wallN, cap / 2), deckN = n - wallN, deckKeep = Math.min(deckN, cap - wallKeep);
        int wallSkip = wallN - wallKeep, deckSkip = deckN - deckKeep, max = wallKeep + deckKeep;
        if (puffs.length < max * F) puffs = new float[Math.max(max * F, puffs.length * 2)];
        int ramp = deckSkip > 0 ? Math.max(1, deckKeep / 5) : 0, wallRamp = wallSkip > 0 ? Math.max(1, wallKeep / 5) : 0;
        int out = 0, deckSeen = 0, wallSeen = 0;
        for (int k = 0; k < n; k++) {
            int from = (int) (order[k] & INDEX) * F;
            boolean wall = scratch[from + 14] > 0;
            int rank = wall ? wallSeen++ - wallSkip : deckSeen++ - deckSkip;
            if (rank < 0) continue;
            System.arraycopy(scratch, from, puffs, out * F, F);
            int fade = wall ? wallRamp : ramp;
            if (rank < fade) puffs[out * F + 7] *= (rank + 1) / (float) (fade + 1);
            out++;
        }
        puffCount = out;
        builtX = cam.x;
        builtY = cam.y;
        builtZ = cam.z;
        builtTime = time;
        builtStorm = storm;
        builtAbove = camAbove;
    }
}
