package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.DomainSkyConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.BreathDeck;
import io.github.rowena151.endoverhaul.domain.BreathTide;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.domain.HeartClouds;
import io.github.rowena151.endoverhaul.domain.HeartSync;
import io.github.rowena151.endoverhaul.domain.SkyBanks;
import io.github.rowena151.endoverhaul.domain.StormBreak;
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
 * frame they are drawn. Visible from the ground, from outside the domain and from above; the particles in
 * {@link BreathLayer} add the close-up texture.
 *
 * <p>Rowen (2026-12-17) wanted vanilla-plus blocky clouds, see-through and layered, in the End's violet and green:
 * every puff, top sheet and far wall mass is drawn as a scatter of soft-edged boxes lined up with the world ("chips",
 * {@link #chips}; {@link #cube}), each partly opaque, lit like vanilla's clouds (top bright, underside dark) and a
 * little brighter or darker than its neighbours, some leaning green. Where many overlap the cloud is dense; at the
 * edges a few loose boxes show.
 */
public final class BreathSky {
    private BreathSky() {}

    static final net.minecraft.resources.ResourceLocation PUFF = io.github.rowena151.endoverhaul.EndOverhaul.id("textures/environment/storm_puff.png");
    private static double builtX = Double.NaN, builtY, builtZ, builtTime, builtStorm;
    private static boolean builtAbove;
    private static long builtKey;
    private static final double MOVE_REBUILD = 8.0;

    /**
     * The boxes of the last build, each {@link #F} floats, in draw order: cells far to near, and within a cell its
     * layers in the order the camera needs (from above: base, top sheet, towers; from below the reverse). A box:
     * centre (relative to where the camera stood), half-width, colour r g b (how high in the deck), alpha, glow, the
     * sprite (0..3), half-height, how much wider than tall its body was (used while breaking it into boxes), its kind
     * ({@link #LOWER} or {@link #UPPER}) and a phase for its churn. Last, for a far wall mass, how far it was pulled in
     * toward the camera ({@link #wall}; 0 for the deck's own boxes).
     */
    static final int F = 15;
    private static final float LOWER = 0, UPPER = 1;
    private static float[] puffs = new float[F * 1024];
    private static int puffCount;

    /**
     * Muted violet-grey: the lit tops, the dark bases and an inner glow, for the full storm and for calm air (T22d: the
     * new-moon calm looked like the full-moon storm). A storm is dark-based and dense; calm air thin, pale and grey.
     * Client render constants, as vanilla's cloud colour is.
     */
    private static final float[] TOP = {0.74F, 0.62F, 0.90F}, BASE = {0.30F, 0.21F, 0.44F}, GLOW = {0.86F, 0.76F, 0.98F};
    /** How much of the deck's lit top the far wall's highest heaps reach: the wall reads as a dark bank, lit only at its crown. */
    private static final float WALL_LIGHT = 0.9F;
    private static final float[] CALM_TOP = {0.74F, 0.64F, 0.90F}, CALM_BASE = {0.46F, 0.36F, 0.62F};
    /**
     * The End's pale green (End Stone's, the gateway's light): Rowen (2026-12-17) wanted the clouds purple with a green
     * End hue. Some chips, mostly toward a body's top, lean to it at their own brightness ({@code deckGreenTint}).
     */
    private static final float[] GREEN = {0.66F, 0.88F, 0.62F};

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BreathSky::render);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> tickSky());
        PackPass.replay(BreathSky::render); // under a shader pack: after it (client/PackPass)
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            builtX = Double.NaN;
            DeckMesh.release();
            HeartSync.clientHearts = HeartSync.Hearts.EMPTY; // the next world starts with none
        });
    }

    /** The storm's strength now (0..1), from the tide. */
    static double strength(Level level) {
        double tide = BreathDeck.strength(DomainSync.clientTideAmplitude <= 0 ? 1.0 : BreathTide.level(level.getDayTime()), EndOverhaulConfig.deckParams());
        // A Dragon Storm (T14) heaps the deck to its full height whatever the tide.
        return Math.max(tide, WeatherClient.stormSky());
    }

    /** How whole the storm stands now: a hole opens in it when its dragon dies and closes when one rises again. */
    static StormBreak.Sky sky() {
        return shownSky;
    }

    private static StormBreak.Sky shownSky = StormBreak.Sky.WHOLE;
    private static long skyOf = Long.MIN_VALUE;

    /**
     * Follows the storm's hole once a tick: straight to where it stands when a domain first comes into view, otherwise at
     * most over {@link #SKY_EASE} ticks, so a dragon raised while the storm still breaks turns it round without a jump.
     */
    private static void tickSky() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || DomainSync.clientLayerRadius <= 0) {
            shownSky = StormBreak.Sky.WHOLE;
            skyOf = Long.MIN_VALUE;
            return;
        }
        DomainSync.Storm s = DomainSync.clientStorm;
        StormBreak.Sky want = StormBreak.sky(s.phase(), mc.level.getGameTime() - s.since(), DomainSkyConfig.params());
        long of = BreathDeck.mix(DomainSync.clientLayerX, DomainSync.clientLayerZ);
        if (of != skyOf) shownSky = want;
        else {
            double step = 1.0 / SKY_EASE;
            // A whole storm has no scraps to speak of: as the hole opens, take the ones it leaves.
            double from = shownSky.whole() ? want.scraps() : shownSky.scraps();
            double to = want.whole() ? from : want.scraps();
            double hole = shownSky.hole() + Mth.clamp(want.hole() - shownSky.hole(), -step, step);
            shownSky = hole <= 0 ? StormBreak.Sky.WHOLE : new StormBreak.Sky(hole, from + Mth.clamp(to - from, -step, step));
        }
        skyOf = of;
    }

    private static final double SKY_EASE = 200;

    /**
     * The player's own Clouds setting (off below 4 chunks, as vanilla's). Not {@code Options.getCloudsType()}: an Iris
     * shader pack that draws its own clouds turns that to Off (Complementary, BSL and most real packs do), which hid the
     * deck under every such pack.
     */
    static CloudStatus clouds(Minecraft mc) {
        return mc.options.getEffectiveRenderDistance() >= 4 ? mc.options.cloudStatus().get() : CloudStatus.OFF;
    }

    private static boolean shown(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.END && DomainSync.clientLayerRadius > 0 && EndOverhaulConfig.deck()
                && clouds(mc) != CloudStatus.OFF;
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
        double whole = StormBreak.at(sky(), r, radius, DomainSkyConfig.params());
        return (float) (in * edge * s * lift * whole * whole);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        if (!EndOverhaulConfig.deckTimingLog()) {
            draw(e);
            return;
        }
        long t0 = System.nanoTime();
        int builds = buildCount;
        draw(e);
        Timing.frame(System.nanoTime() - t0, buildCount != builds, puffCount);
    }

    /** Rebuilds so far (the timing log counts them). */
    private static int buildCount;
    /** Nanoseconds the last rebuild took, its boxes included (the timing log reports them). */
    private static long buildNanos;
    /** Nanoseconds the last frame spent building its boxes on the CPU (none with the cached mesh, which only draws). */
    private static long boxNanos;
    /** Nanoseconds the last rebuild spent writing and uploading the cached mesh. */
    private static long uploadNanos;

    /** Debug ({@code deckTimingLog}): what drawing the storm costs per frame, logged every five seconds. */
    private static final class Timing {
        static int frames, builds;
        static long total, worst, build, lastAt, gaps, since, boxes, uploads;

        static void frame(long nanos, boolean built, int count) {
            long now = System.nanoTime();
            if (lastAt != 0) gaps += now - lastAt;
            lastAt = now;
            if (since == 0) since = now;
            frames++;
            total += nanos;
            boxes += boxNanos;
            worst = Math.max(worst, nanos);
            if (built) {
                builds++;
                build += buildNanos;
                uploads += uploadNanos;
            }
            if (now - since < 5_000_000_000L) return;
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info(
                    "Storm deck timing ({}): {} frames, {} boxes, draw {} ms a frame on average (worst {} ms; building the boxes {} ms), {} rebuilds averaging {} ms (uploading the mesh {} ms), a frame every {} ms",
                    EndOverhaulConfig.deckCachedMesh() && DeckMesh.available() ? "cached mesh" : "built each frame", frames, count,
                    String.format(java.util.Locale.ROOT, "%.3f", total / 1e6 / frames), String.format(java.util.Locale.ROOT, "%.2f", worst / 1e6),
                    String.format(java.util.Locale.ROOT, "%.3f", boxes / 1e6 / frames),
                    builds, String.format(java.util.Locale.ROOT, "%.2f", builds == 0 ? 0.0 : build / 1e6 / builds),
                    String.format(java.util.Locale.ROOT, "%.2f", builds == 0 ? 0.0 : uploads / 1e6 / builds),
                    String.format(java.util.Locale.ROOT, "%.1f", gaps / 1e6 / Math.max(1, frames - 1)));
            frames = builds = 0;
            total = worst = build = gaps = since = boxes = uploads = 0;
        }
    }

    private static void draw(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean deck = shown(mc);
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = WeatherClient.deckTime(partial); // the game's clock, quickened in a Dragon Storm (T14)
        Vec3 cam = e.getCamera().getPosition();
        // Out as far as the far plane allows (Rowen: the clouds stopped far too close in), up to deckDrawDistance.
        float view = (float) Mth.clamp(mc.gameRenderer.getDepthFar() * 0.9, 256.0, Math.max(256, EndOverhaulConfig.deckView()));
        // Placed Dragon Hearts breathe clouds of their own, deck or no deck (V1-F).
        java.util.List<net.minecraft.core.BlockPos> hearts = heartsNear(mc, cam, view + EndOverhaulConfig.heartCloudRadius());
        if (!deck && hearts.isEmpty()) return;
        int radius = deck ? DomainSync.clientLayerRadius : 0;
        double cx = DomainSync.clientLayerX + 0.5, cz = DomainSync.clientLayerZ + 0.5;
        double wallReach = EndOverhaulConfig.deckWallOpacity() > 0 ? EndOverhaulConfig.deckWallParams().reach() : 0;
        if (deck && hearts.isEmpty() && Math.hypot(cam.x - cx, cam.z - cz) > radius + Math.max(view, wallReach)) return;
        BreathDeck.Params p = EndOverhaulConfig.deckParams();
        boolean fast = clouds(mc) == CloudStatus.FAST;
        boolean cached = EndOverhaulConfig.deckCachedMesh() && DeckMesh.available();
        long key = ((long) DomainSync.clientLayerX * 31 + DomainSync.clientLayerZ) * 31 + radius * 7L + (fast ? 1 : 0) + Float.floatToIntBits(view)
                + hearts.hashCode() * 0x9E3779B1L + (deck ? 3 : 0) + (cached ? 0x51 : 0);
        // Crossing the deck's sheet level flips each cell's layer order: rebuild then too.
        boolean above = cam.y > BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude) + BreathDeck.SHEET_Y;
        if (Double.isNaN(builtX) || key != builtKey || time - builtTime >= EndOverhaulConfig.deckRebuildTicks() || time < builtTime
                || cam.distanceToSqr(builtX, builtY, builtZ) > MOVE_REBUILD * MOVE_REBUILD || above != builtAbove) {
            long b0 = System.nanoTime();
            build(mc, cam, time, cx, cz, radius, view, fast, p, deck, hearts);
            builtKey = key;
            if (cached) {
                // How far a box may move against the camera before the next rebuild: the camera's move that forces one,
                // and the drift over the ticks between rebuilds (twice over, for the drift's change across the camera's move).
                double[] d = deck ? BreathDeck.drift(cam.x - cx, cam.z - cz, radius, p) : new double[] {0, 0};
                float margin = (float) (MOVE_REBUILD + 1.0 + 2.0 * Math.hypot(d[0], d[1]) * (EndOverhaulConfig.deckRebuildTicks() + 1));
                long u0 = System.nanoTime();
                DeckMesh.upload(puffs, F, puffCount, margin, churn(), BreathSky::faceColour);
                uploadNanos = System.nanoTime() - u0;
            } else {
                DeckMesh.clear();
                uploadNanos = 0;
            }
            buildCount++;
            buildNanos = System.nanoTime() - b0;
        }
        if (puffCount == 0) return;
        // Between builds every puff glides with the drift where the camera is: the cells in view all move very
        // nearly that way, and a build is never more than a few ticks old.
        double[] drift = deck ? BreathDeck.drift(cam.x - cx, cam.z - cz, radius, p) : new double[] {0, 0};
        double dt = time - builtTime;
        float ox = (float) (builtX - cam.x + drift[0] * dt), oy = (float) (builtY - cam.y), oz = (float) (builtZ - cam.z + drift[1] * dt);
        // A storm churns: its puffs heave and swell; calm air hardly moves. Two phases at fixed rates, each wrapped to a
        // whole turn in double first, so they stay smooth however old the world is.
        float churn = churn();
        float heavePhase = (float) ((time * 0.04) % (Math.PI * 2)), swellPhase = (float) ((time * 0.052) % (Math.PI * 2));
        // This stage runs with the camera's rotation already on the model-view matrix: positions are camera-relative.
        // With an Iris shader pack drawing the world the bound target is the pack's own and its programs stand in for
        // vanilla's, so the layer below comes out empty (the deck vanished): the boxes are then drawn straight over the
        // world, each at the layer's opacity (a little denser where they overlap).
        if (DeckMesh.shaderPackInUse() && !PackPass.replaying()) {
            drawDirect(mc, ox, oy, oz, churn, heavePhase, swellPhase, cam);
            return;
        }
        // The boxes are drawn into a layer of their own first (with the world's depth, so the ground still hides them),
        // nearer boxes over farther ones and hiding them, and the layer is then laid over the world at one opacity: the
        // clouds are evenly see-through, with no streaks where boxes overlap (as Better Clouds does it).
        int target = beginLayer(mc);
        // A far wall mass is fixed in the world (no drift) and was pulled in toward the camera: it moves with the camera
        // only by its pull, so it keeps its true bearing between builds instead of swimming like something near.
        float mx = (float) (builtX - cam.x), my = (float) (builtY - cam.y), mz = (float) (builtZ - cam.z);
        boolean drawn = cached && DeckMesh.draw(ox, oy, oz, mx, my, mz, churn, heavePhase, swellPhase);
        boxNanos = 0;
        if (!drawn) {
            // Without the cached mesh: the same boxes built again this frame.
            long g0 = System.nanoTime();
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < puffCount; i++) {
                int o = i * F;
                float pull = puffs[o + 14];
                if (pull > 0) cube(b, o, mx * pull, my * pull, mz * pull, churn, heavePhase, swellPhase);
                else cube(b, o, ox, oy, oz, churn, heavePhase, swellPhase);
            }
            var mesh = b.build();
            boxNanos = System.nanoTime() - g0;
            if (mesh != null) {
                BufferUploader.drawWithShader(mesh);
                drawn = true;
            }
        }
        // Nothing drawn: laid at no opacity, only putting the target and the state back.
        float op = (float) (EndOverhaulConfig.deckLayerOpacity() * (1 - Starveil.over(cam.y) * (1 - io.github.rowena151.endoverhaul.config.SkyConfig.veilStormShow())));
        layLayer(mc, target, drawn ? op : 0.0F);
    }

    /**
     * Binds the clouds' own layer, cleared and with the world's depth, set up to take boxes. Returns the target that was
     * bound, for {@link #layLayer}.
     */
    static int beginLayer(Minecraft mc) {
        int target = GlStateManager.getBoundFramebuffer();
        RenderTarget main = mc.getMainRenderTarget();
        int w = main.width, h = main.height;
        if (layer == null || layer.isStencilEnabled() != main.isStencilEnabled()) {
            if (layer != null) layer.destroyBuffers();
            layer = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            // The depth copy needs the same depth format as the world's (a stencil changes it).
            if (main.isStencilEnabled()) layer.enableStencil();
            layer.setClearColor(0, 0, 0, 0);
        } else if (layer.width != w || layer.height != h) layer.resize(w, h, Minecraft.ON_OSX);
        layer.clear(Minecraft.ON_OSX);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, layer.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        layer.bindWrite(true);
        RenderSystem.enableBlend();
        // Colour blends over what is behind (so the layer holds colour times coverage); coverage adds up in alpha.
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PUFF);
        return target;
    }

    /** Lays the clouds' layer over {@code target} at one opacity and puts the drawing state back. */
    static void layLayer(Minecraft mc, int target, float op) {
        int w = mc.getMainRenderTarget().width, h = mc.getMainRenderTarget().height;
        // Lay the layer over the world: its colour already carries its coverage, so it adds in at the layer's opacity
        // and covers what is behind by that coverage. Coverage goes into the target's alpha too, as translucent blocks'
        // does: under Fabulous the bound target is the translucent one, which is composited by its alpha.
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
        GlStateManager._viewport(0, 0, w, h);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, 1, 0, 1, -1, 1), VertexSorting.ORTHOGRAPHIC_Z);
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderTexture(0, layer.getColorTextureId());
        BufferBuilder q = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        q.addVertex(0, 0, 0).setUv(0, 0).setColor(op, op, op, op);
        q.addVertex(1, 0, 0).setUv(1, 0).setColor(op, op, op, op);
        q.addVertex(1, 1, 0).setUv(1, 1).setColor(op, op, op, op);
        q.addVertex(0, 1, 0).setUv(0, 1).setColor(op, op, op, op);
        BufferUploader.drawWithShader(q.buildOrThrow());
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(projection, sorting);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** Every box's opacity is scaled by this as it is written ({@link #drawDirect}; 1 when drawn into the layer). */
    private static float alphaScale = 1.0F;

    /** The shader-pack path: the same boxes, built this frame, drawn over the world at {@code deckLayerOpacity} each. */
    private static void drawDirect(Minecraft mc, float ox, float oy, float oz, float churn, float heavePhase, float swellPhase, Vec3 cam) {
        float mx = (float) (builtX - cam.x), my = (float) (builtY - cam.y), mz = (float) (builtZ - cam.z);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PUFF);
        long g0 = System.nanoTime();
        alphaScale = (float) (EndOverhaulConfig.deckLayerOpacity() * (1 - Starveil.over(cam.y) * (1 - io.github.rowena151.endoverhaul.config.SkyConfig.veilStormShow())));
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        try {
            for (int i = 0; i < puffCount; i++) {
                int o = i * F;
                float pull = puffs[o + 14];
                if (pull > 0) cube(b, o, mx * pull, my * pull, mz * pull, churn, heavePhase, swellPhase);
                else cube(b, o, ox, oy, oz, churn, heavePhase, swellPhase);
            }
        } finally {
            alphaScale = 1.0F;
        }
        var mesh = b.build();
        boxNanos = System.nanoTime() - g0;
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** How much the last build's puffs heave and swell: a storm churns, calm air hardly moves. */
    private static float churn() {
        return (float) (EndOverhaulConfig.deckChurn() * (0.15 + 0.85 * builtStorm));
    }

    /** Box {@code o}'s colour on face {@code face} of {@link DeckMesh} (top, bottom, x, x, z, z), lit as {@link #cube} lights it. */
    static void faceColour(float[] puffs, int o, int face, float[] out) {
        float light = face == 0 ? FACE_TOP : face == 1 ? FACE_BOTTOM : face < 4 ? FACE_X : FACE_Z;
        float glow = puffs[o + 8];
        for (int c = 0; c < 3; c++) out[c] = Math.min(1.0F, (puffs[o + 4 + c] + (GLOW[c] - puffs[o + 4 + c]) * glow) * light);
    }

    /** The sheet colour when it is seen from above (its green boxes show only then), else null. */
    private static float[] topSheet;

    /** The clouds' own layer (see {@link #render}), the size of the window. */
    private static RenderTarget layer;

    /** Light on a cube's faces, as vanilla's clouds: the top lit, the sides a little darker, the underside darkest. */
    private static final float FACE_TOP = 1.0F, FACE_X = 0.86F, FACE_Z = 0.8F, FACE_BOTTOM = 0.74F;

    /**
     * One chip, a see-through box lined up with the world's axes (Rowen, 2026-12-17: Minecraft is a cube game, as
     * Better Clouds' clouds are): its half-width {@code r}, half-height the entry's field 10. Only the faces turned to
     * the camera are drawn (a box is convex, so they never overlap on screen), each the soft square sprite, so a box's
     * edges are soft and overlapping boxes build up density where a cloud is thick.
     */
    private static void cube(BufferBuilder b, int o, float ox, float oy, float oz, float churn, float heavePhase, float swellPhase) {
        float phase = puffs[o + 13], r0 = puffs[o + 3];
        float heave = Mth.sin(heavePhase + phase) * churn, swell = 1.0F + 0.5F * churn * Mth.sin(swellPhase + phase * 1.7F);
        float x = puffs[o] + ox, y = puffs[o + 1] + oy + heave * r0, z = puffs[o + 2] + oz;
        float hx = r0 * swell, hy = puffs[o + 10] * swell;
        // A box the camera is in (or nearly) thins away, so a body is never a wall in the face.
        float d = (float) Math.sqrt(x * x + y * y + z * z);
        float near = Mth.clamp((d - hx * 0.5F) / (hx * 1.2F), 0.0F, 1.0F);
        float a = puffs[o + 7] * near * alphaScale;
        if (a < 0.01F) return;
        int sprite = (int) puffs[o + 9];
        float u0 = (sprite & 1) * 0.25F, v0 = (sprite >> 1) * 0.5F, u1 = u0 + 0.25F, v1 = v0 + 0.5F;
        float glow = puffs[o + 8];
        float cr = puffs[o + 4] + (GLOW[0] - puffs[o + 4]) * glow, cg = puffs[o + 5] + (GLOW[1] - puffs[o + 5]) * glow,
                cb = puffs[o + 6] + (GLOW[2] - puffs[o + 6]) * glow;
        float x0 = x - hx, x1 = x + hx, y0 = y - hy, y1 = y + hy, z0 = z - hx, z1 = z + hx;
        // The camera is at the origin: a face is seen when the camera is on its outer side.
        if (y1 < 0) face(b, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, u0, v0, u1, v1, cr, cg, cb, FACE_TOP, a);
        else if (y0 > 0) face(b, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, cr, cg, cb, FACE_BOTTOM, a);
        if (x1 < 0) face(b, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, u0, v0, u1, v1, cr, cg, cb, FACE_X, a);
        else if (x0 > 0) face(b, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, u0, v0, u1, v1, cr, cg, cb, FACE_X, a);
        if (z1 < 0) face(b, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, u0, v0, u1, v1, cr, cg, cb, FACE_Z, a);
        else if (z0 > 0) face(b, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, u0, v0, u1, v1, cr, cg, cb, FACE_Z, a);
    }

    private static void face(BufferBuilder b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy,
            float dz, float u0, float v0, float u1, float v1, float r, float g, float bl, float light, float a) {
        float fr = Math.min(1.0F, r * light), fg = Math.min(1.0F, g * light), fb = Math.min(1.0F, bl * light);
        b.addVertex(ax, ay, az).setUv(u0, v1).setColor(fr, fg, fb, a);
        b.addVertex(bx, by, bz).setUv(u0, v0).setColor(fr, fg, fb, a);
        b.addVertex(cx, cy, cz).setUv(u1, v0).setColor(fr, fg, fb, a);
        b.addVertex(dx, dy, dz).setUv(u1, v1).setColor(fr, fg, fb, a);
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
        float loom = (float) EndOverhaulConfig.deckWallLoom(), haze = (float) EndOverhaulConfig.deckWallHaze(), rise = (float) EndOverhaulConfig.deckWallRise();
        float[] fog = RenderSystem.getShaderFogColor();
        double flashChance = EndOverhaulConfig.deckWallFlashChance();
        double start = limit * 0.55;
        StormBreak.Sky sky = sky();
        StormBreak.Params bp = DomainSkyConfig.params();
        for (StormWall.Mass m : StormWall.masses(seed, camX, camZ, radius, start, strength, p.rimFade(), wp)) {
            if (n >= INDEX - 32) break;
            double vx = m.x() - camX, vy = base + m.y() - cam.y, vz = m.z() - camZ;
            double d = Math.sqrt(vx * vx + vy * vy + vz * vz);
            // Grows in where the near cells thin out, so the two never leave a gap or a seam.
            double dist = Math.hypot(m.x(), m.z()), whole = sky.whole() ? 1 : StormBreak.at(sky, dist, radius, bp);
            float a = show * (float) (m.weight() * StormBreak.weight(whole) * whole) * Mth.clamp((float) ((d - start) / (limit * 0.3)), 0.0F, 1.0F);
            if (a < 0.012F) continue;
            float k = d > shell ? (float) (shell / d) : 1.0F, scale = (float) Math.pow(k, 1.0F - loom);
            float far = (float) Mth.clamp(d / wp.reach(), 0.0, 1.0);
            float h = (float) m.rise(), mist = haze * far * far * (3 - 2 * far);
            double torn = StormBreak.rim(sky, dist, radius, bp);
            float glow = (float) StormWall.flash(m.group(), time, Math.max(strength * whole, torn), flashChance + DomainSkyConfig.edgeFlashChance() * torn) * (1.0F - 0.4F * h);
            float[] pr = proto;
            pr[0] = (float) vx * k;
            // Pulled in from far off, a mass also stands taller than its true height by deckWallRise (its height over the
            // deck and its own body), so the bank still towers from 600 blocks and more instead of lying low.
            float lift = (float) Math.pow(k, -rise);
            pr[1] = (float) ((base - cam.y) * k + m.y() * k * lift);
            pr[2] = (float) vz * k;
            pr[3] = (float) m.r() * scale * Mth.sqrt(lift);
            for (int q = 0; q < 3; q++) {
                float c = bottom[q] + (top[q] - bottom[q]) * h * WALL_LIGHT;
                pr[4 + q] = c + (fog[q] - c) * mist;
            }
            pr[7] = a;
            pr[8] = glow;
            pr[11] = (float) m.stretch() / lift;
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
    private static double chipSize = 12, chipDensity = 1.2, chipOpacity = 0.95, chipHeight = 0.5, greenTint;

    /**
     * Entry {@code o}'s colour: {@code from} (its first three values) brightened by {@code lit}, then leaned by
     * {@code green} (0..1) toward the End's green at the same brightness.
     */
    private static void tint(int o, float[] from, float lit, float green) {
        float r = from[from == proto ? 4 : 0] * lit, g = from[from == proto ? 5 : 1] * lit, b = from[from == proto ? 6 : 2] * lit;
        float lum = 0.3F * r + 0.59F * g + 0.11F * b, k = 1.15F * lum / (0.3F * GREEN[0] + 0.59F * GREEN[1] + 0.11F * GREEN[2]);
        scratch[o + 4] = Math.min(1.0F, r + (GREEN[0] * k - r) * green);
        scratch[o + 5] = Math.min(1.0F, g + (GREEN[1] * k - g) * green);
        scratch[o + 6] = Math.min(1.0F, b + (GREEN[2] * k - b) * green);
    }

    /** The body being broken into chips: filled in as one puff would be, then {@link #chips} scatters it. */
    private static final float[] proto = new float[F];

    /**
     * Breaks one cloud body ({@link #proto}: centre, radius, colour, alpha and the rest as for one puff) into chips, as
     * entries from {@code n}: soft-edged boxes, lined up with the world, scattered through the body's volume (wider
     * than tall by its stretch), a little lighter at the top, varied in shade and some of them green, and only partly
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
        if (d > limit * 0.75) keep = 1;
        else if (d > limit * 0.5) keep = Math.max(1, Math.round(all * 0.4F));
        if (fast) keep = Math.max(1, keep / 2);
        if (keep < all) hs = Math.min(r * 1.1, hs * Math.sqrt((double) all / keep));
        double rh = Math.max(0, r * Math.sqrt(st) * 0.8 - hs * 0.4), rv = r / Math.sqrt(st) * 0.45;
        float a = proto[7] * (float) (keep == 1 ? Math.max(chipOpacity, 0.85) : chipOpacity);
        // Weak spots 2026-12-18: a far wall mass drawn as one chip was a flat box as wide as the whole mass, so the far
        // storm lay low. Now it keeps the mass's proportions: a wide one stays one box, a tall one (a tower) is a stack
        // of two or three billows narrowing upward, so the bank towers in lumps and never as a palisade of columns.
        if (keep == 1 && proto[14] > 0) return wallChips(n, seed, r, st, a, keyHi);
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
            double up = rv > 0 ? dy / rv : 0;
            float lit = (float) ((1 + 0.14 * up) * (0.9 + 0.2 * BreathDeck.unit(cs, 5)));
            // Violet and green don't blend (half and half is grey): a share of the chips, more of them near the top, go
            // clearly green and the rest stay violet, so both hues read side by side as they do in End Stone and chorus.
            double gu = BreathDeck.unit(cs, 9);
            // (Only in a body's upper half: a green box low down reads as a dark smudge from below.)
            tint(o, proto, lit, (float) (withNear && up > 0 && gu < 0.2 + 0.3 * up ? greenTint : 0.0)); // not on the far wall's big masses
            scratch[o + 7] = a;
            scratch[o + 9] = (int) (BreathDeck.unit(cs, 6) * 4) & 3;
            scratch[o + 10] = (float) (scratch[o + 3] * chipHeight * (0.85 + 0.3 * BreathDeck.unit(cs, 7)));
            scratch[o + 13] = proto[13] + j * 1.3F;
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
     * A cell's top sheet as a layer of flat boxes: a jittered grid lined up with the world, thinning toward the
     * sheet's ragged edge (far off, half as many and twice the size). Returns the new entry count.
     */
    private static int sheetChips(int n, long seed, double px, double py, double pz, double half, float[] col, float a, double d, float limit, boolean fast,
            long key, float cellD) {
        double size = chipSize * 0.8;
        if (d > limit * 0.75) size *= 3;
        else if (d > limit * 0.5 || fast) size *= 2;
        double step = size * 2.0;
        int k = Math.max(1, (int) Math.ceil(half / step));
        // From below the sheets are only a thin veil over the boxes' undersides, so these stay distinct.
        float chipA = a * (float) chipOpacity * (topSheet != null ? 0.85F : 0.45F);
        for (int gx = -k; gx <= k; gx++)
            for (int gz = -k; gz <= k; gz++) {
                long cs = BreathDeck.mix(seed, (gx + 64) * 131 + gz + 64);
                double x = (gx + (BreathDeck.unit(cs, 1) - 0.5) * 0.5) * step, z = (gz + (BreathDeck.unit(cs, 2) - 0.5) * 0.5) * step;
                double edge = Mth.clamp((half * (0.85 + 0.25 * BreathDeck.unit(cs, 3)) - Math.sqrt(x * x + z * z)) / (half * 0.35), 0.0, 1.0);
                if (edge <= 0.02) continue;
                if (n >= INDEX - 2) return n;
                int o = room(n);
                scratch[o] = (float) (px + x);
                scratch[o + 1] = (float) (py + (BreathDeck.unit(cs, 4) - 0.5) * 1.5);
                scratch[o + 2] = (float) (pz + z);
                scratch[o + 3] = (float) (size * (0.85 + 0.3 * BreathDeck.unit(cs, 5)));
                float lit = (float) (0.92 + 0.16 * BreathDeck.unit(cs, 6));
                double gu = BreathDeck.unit(cs, 8);
                tint(o, col, lit, (float) (col == topSheet && gu < 0.2 ? greenTint * 0.9 : 0.0));
                scratch[o + 7] = chipA * (float) edge;
                scratch[o + 8] = 0;
                scratch[o + 9] = (int) (BreathDeck.unit(cs, 7) * 4) & 3;
                scratch[o + 10] = (float) Math.max(1.0, scratch[o + 3] * chipHeight * 0.4);
                scratch[o + 12] = LOWER;
                scratch[o + 13] = (float) (BreathDeck.unit(cs, 9) * Math.PI * 2);
                scratch[o + 14] = 0;
                // Far to near within the sheet too: the boxes write depth in the clouds' layer, so a nearer one drawn
                // first would cut its soft edge out of a farther one.
                double cd = Math.sqrt((px + x) * (px + x) + (pz + z) * (pz + z) + py * py * 0.25);
                order[n] = key | (Math.max(0, Math.min(1023, 1023 - (long) ((cd - cellD + 128) * 4))) << 20) | n;
                n++;
            }
        return n;
    }

    /** Sort keys: the cell's distance (high 32 bits), the layer (2 bits), the puff's distance in its cell (10 bits), the index (20 bits). */
    private static long[] order = new long[1024];
    private static float[] scratch = new float[F * 1024];
    private static final long INDEX = (1L << 20) - 1;

    /** A far wall mass as chips with its own proportions (see {@link #chips}). */
    private static int wallChips(int n, long seed, double r, double st, float a, long keyHi) {
        double halfW = r * Math.sqrt(st) * 0.62, height = r / Math.sqrt(st) * 1.24;
        int stack = st >= 0.85 ? 1 : Mth.clamp((int) Math.round(1.1 / st), 2, 3);
        double bottom = proto[1] - height * 0.5, step = height / stack;
        for (int i = 0; i < stack && n < INDEX - 2; i++) {
            long cs = BreathDeck.mix(seed, i + 40);
            int o = room(n);
            System.arraycopy(proto, 0, scratch, o, F);
            double t = stack == 1 ? 0 : i / (double) (stack - 1);
            double w = halfW * (1.1 - 0.4 * t) * (0.85 + 0.3 * BreathDeck.unit(cs, 1));
            scratch[o] += (float) ((BreathDeck.unit(cs, 2) - 0.5) * halfW * 0.5 * t);
            scratch[o + 2] += (float) ((BreathDeck.unit(cs, 3) - 0.5) * halfW * 0.5 * t);
            scratch[o + 1] = (float) (bottom + (i + 0.5) * step);
            scratch[o + 3] = (float) w;
            scratch[o + 10] = (float) Math.min(w * 1.2, step * 0.5 * (stack == 1 ? 1.0 : 1.3));
            tint(o, proto, (float) ((1 + 0.12 * t) * (0.92 + 0.16 * BreathDeck.unit(cs, 5))), 0.0F);
            scratch[o + 7] = a;
            scratch[o + 9] = (int) (BreathDeck.unit(cs, 6) * 4) & 3;
            scratch[o + 13] = proto[13] + i * 1.3F;
            order[n] = keyHi | n;
            n++;
        }
        return n;
    }

    /**
     * How much of box {@code o} shows to an eye over the Starveil at {@code camY}: 1 well under the sheet, 0 at it. A far wall
     * mass was pulled in toward the camera, so it goes by its bearing: gone before it reaches the horizon.
     */
    private static float underVeil(int o, double camY, boolean wall) {
        float top = puffs[o + 1] + puffs[o + 10];
        float t;
        if (wall) t = (-top / Math.max(1.0F, (float) Math.hypot(puffs[o], puffs[o + 2])) - 0.06F) / 0.14F;
        else t = (float) (io.github.rowena151.endoverhaul.config.SkyConfig.veilY() - 4 - (camY + top)) / io.github.rowena151.endoverhaul.config.SkyConfig.veilCloudClear();
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3 - 2 * t);
    }

    /** The storm's one colour as it shows through the Starveil from over it. */
    private static final float[] VEILED = {0.46F, 0.40F, 0.72F};

    /** The scratch offset for entry {@code n}, growing the arrays when full (and never past what the index bits hold). */
    private static int room(int n) {
        if ((n + 1) * F > scratch.length) {
            scratch = Arrays.copyOf(scratch, scratch.length * 2);
            order = Arrays.copyOf(order, order.length * 2);
        }
        return n * F;
    }

    /**
     * One cell to draw: where it is from the camera (x, z), its deck height, weight, shape, growth, storm strength, glow and
     * seed. {@code near} is its squared distance across (x, z) and {@code order} the key the build runs the cells by (that
     * plus a quarter of its height off the camera, squared), both worked out once. A deck cell keeps its index and place
     * in the domain ({@code cellX}, {@code cellZ}) and its life (in {@code grow}) instead of its growth, strength and glow,
     * which are worked out only if it is drawn (most cells in reach are past the box budget: at a big domain's heart ~175
     * of ~4,700).
     */
    private record Job(double wx, double wz, double near, double order, double base, double weight, long shape, double grow, double strength, float flash,
            long seed, int index, double cellX, double cellZ) {}

    /** About how many boxes a storm cell near by is made of. */
    private static final double BOXES_A_CELL = 130;

    /**
     * The deck's cells, nearest across ({@link Job#near}) first, popped one at a time: a binary heap built in linear time,
     * so a build that draws a few hundred out of thousands of cells never sorts them all. At most {@code cap} come out (the
     * nearest {@code deckJobCap}, as the old sort-and-cut kept).
     */
    private static final class NearHeap {
        private final Job[] a;
        private int size, left;

        NearHeap(java.util.List<Job> jobs, int cap) {
            a = jobs.toArray(new Job[0]);
            size = a.length;
            left = Math.max(0, cap);
            for (int i = size / 2 - 1; i >= 0; i--) down(i);
        }

        @javax.annotation.Nullable
        Job peek() {
            return size == 0 || left <= 0 ? null : a[0];
        }

        Job poll() {
            Job top = a[0];
            a[0] = a[--size];
            a[size] = null;
            left--;
            if (size > 0) down(0);
            return top;
        }

        private void down(int i) {
            Job x = a[i];
            while (true) {
                int c = 2 * i + 1;
                if (c >= size) break;
                if (c + 1 < size && a[c + 1].near() < a[c].near()) c++;
                if (a[c].near() >= x.near()) break;
                a[i] = a[c];
                i = c;
            }
            a[i] = x;
        }
    }

    private static final java.util.Comparator<Job> BY_NEAR = java.util.Comparator.comparingDouble(Job::near),
            BY_ORDER = java.util.Comparator.comparingDouble(Job::order);

    static HeartClouds.Params heartParams() {
        return new HeartClouds.Params(EndOverhaulConfig.heartCloudRadius(), EndOverhaulConfig.heartCloudCells(), EndOverhaulConfig.heartCloudCycle(),
                EndOverhaulConfig.heartCloudDensity());
    }

    /** The top of the ground over a Heart (its own y where the chunk isn't loaded). */
    private static int surfaceOver(Minecraft mc, net.minecraft.core.BlockPos h) {
        if (mc.level == null || !mc.level.hasChunk(h.getX() >> 4, h.getZ() >> 4)) return h.getY();
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(mc.level, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, h.getX(), h.getZ());
    }

    /** The placed Hearts breathing within {@code reach} of the camera (V1-F, from {@link HeartSync}); none with Clouds off. */
    private static java.util.List<net.minecraft.core.BlockPos> heartsNear(Minecraft mc, Vec3 cam, double reach) {
        HeartSync.Hearts h = HeartSync.clientHearts;
        if (mc.level == null || h.positions().length == 0 || !EndOverhaulConfig.heartClouds() || clouds(mc) == CloudStatus.OFF
                || !h.dimension().equals(mc.level.dimension().location().toString())) return java.util.List.of();
        java.util.List<net.minecraft.core.BlockPos> out = new java.util.ArrayList<>();
        for (net.minecraft.core.BlockPos p : h.list())
            if (Math.hypot(p.getX() + 0.5 - cam.x, p.getZ() + 0.5 - cam.z) < reach) out.add(p);
        return out;
    }

    /** How a sky's cells are coloured and how thick they are: its lit tops and dark bases, how stormy (0..1), and the deck's opacities and tower numbers. */
    record Look(float[] top, float[] bottom, float storm, float opacity, float sheetOpacity, double tall, double towerShare) {}

    /**
     * One storm cell as boxes, added to the list from {@code n}: its centre from the camera ({@code wx}, {@code up},
     * {@code wz}), how much of it is there, its shape, growth and storm strength, its glow and its seed. Its boxes grow
     * fewer and bigger toward {@code limit} and fade out at {@code sight}. Returns the new count.
     */
    private static int cellBoxes(int n, double wx, double wz, double up, double weight, long shape, double grow, double cs, float flash, long cellSeed, Look look,
            float limit, float sight, boolean fast) {
        float[] top = look.top(), bottom = look.bottom();
        float storm = look.storm(), opacity = look.opacity(), sheetOpacity = look.sheetOpacity();
        double tall = look.tall(), towerShare = look.towerShare();
        boolean above = up < -BreathDeck.SHEET_Y;
        int lowRank = above ? 0 : 2, upRank = above ? 2 : 0;
        float[] sheetCol = new float[3];
        for (int q = 0; q < 3; q++) sheetCol[q] = bottom[q] + (top[q] - bottom[q]) * (above ? 0.8F : 0.3F);
        topSheet = above ? sheetCol : null;
        // Cells sort far to near by their centre; a cell's own quads keep its layer order.
        float cellD = (float) Math.sqrt(wx * wx + wz * wz + up * up * 0.25);
        long cellKey = (long) (Integer.MAX_VALUE - Float.floatToIntBits(cellD)) << 32;
        int sheetNo = 0;
        if (sheetOpacity > 0)
            for (BreathDeck.Sheet sh : BreathDeck.sheets(shape, grow, cs)) {
                sheetNo++;
                double px = wx + sh.x(), pz = wz + sh.z(), py = up + sh.y();
                double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
                float fade = (float) Mth.clamp((sight - d) / (sight * 0.3), 0.0, 1.0);
                float a = (float) (weight * sh.density()) * fade * sheetOpacity * opacity;
                if (a < 0.012F) continue;
                // the sheet: the middle layer
                n = sheetChips(n, BreathDeck.mix(cellSeed, 900 + sheetNo), px, py, pz, sh.half(), sheetCol, a, d, limit, fast,
                        cellKey | (1L << 30), cellD);
            }
        int j = 0;
        boolean fringeFar = wx * wx + wz * wz > limit * 0.4 * (limit * 0.4);
        for (BreathDeck.Puff puff : BreathDeck.puffs(shape, grow, cs, towerShare)) {
            j++;
            if (fast && !puff.core()) continue;
            // Far off the thin fringe puffs are lost in the body anyway: leave them out to spend the cap near by.
            if (!puff.core() && fringeFar) continue;
            double px = wx + puff.x(), pz = wz + puff.z(), py = up + puff.y();
            double d = Math.sqrt(px * px + pz * pz + py * py * 0.25);
            float fade = (float) Mth.clamp((sight - d) / (sight * 0.3), 0.0, 1.0);
            float a = (float) weight * fade * (puff.core() ? opacity : opacity * 0.45F);
            if (a < 0.012F) continue;
            float[] pr = proto;
            // How high in the deck it sits (0 underside .. 1 tower top): the colour runs from the dark base up.
            // A storm's base is dark well up into the body; calm air's lightens quickly (pale, thin).
            float h = (float) Math.pow(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0), 0.5 + 0.7 * storm);
            // A tower standing out of the deck catches the light, seen from above: at least as lit as the deck's top.
            if (puff.upper() && above) h = 0.75F + 0.25F * (float) Math.sqrt(Mth.clamp((puff.y() + puff.r() * 0.5 + 2) / tall, 0.0, 1.0));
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
            long rank = puff.upper() ? upRank : lowRank;
            // Seeded by the puff's own shade (fixed for the puff whatever else the cell adds), not its place in the list.
            n = chips(n, BreathDeck.mix(cellSeed, Float.floatToIntBits(puff.shade())), d, limit, fast, cellKey | (rank << 30), cellD, true);
        }
        return n;
    }

    /** The colours of a sky as stormy as {@code storm} (0..1). */
    private static Look look(float storm, double strength, double towerShare) {
        float[] top = new float[3], bottom = new float[3];
        for (int c = 0; c < 3; c++) {
            top[c] = CALM_TOP[c] + (TOP[c] - CALM_TOP[c]) * storm;
            bottom[c] = CALM_BASE[c] + (BASE[c] - CALM_BASE[c]) * storm;
        }
        double calm = EndOverhaulConfig.deckCalmOpacity();
        return new Look(top, bottom, storm, (float) (EndOverhaulConfig.deckOpacity() * (calm + (1 - calm) * storm)), (float) EndOverhaulConfig.deckSheetOpacity(),
                thickness(strength), towerShare);
    }

    private static void readChips() {
        chipSize = EndOverhaulConfig.deckChipSize();
        chipDensity = EndOverhaulConfig.deckChipDensity();
        chipOpacity = EndOverhaulConfig.deckChipOpacity();
        chipHeight = EndOverhaulConfig.deckChipHeight();
        greenTint = EndOverhaulConfig.deckGreenTint();
    }

    /**
     * A bank of the sky layer's drifting storm ({@link SkyStorms}) as boxes in the deck's own look, sorted for an eye from
     * which the bank's middle lies at ({@code x}, {@code y}, {@code z}): {@link #F} floats each, placed from the bank's middle. Not faded with distance
     * (they outlast the eye's moves: {@link SkyStorms} fades the whole bank).
     */
    static float[] bankBoxes(SkyBanks.Bank bank, double x, double y, double z, float limit, boolean fast) {
        readChips();
        greenTint *= io.github.rowena151.endoverhaul.config.SkyStormConfig.green();
        Look look = look((float) bank.strength(), bank.strength(), io.github.rowena151.endoverhaul.config.SkyStormConfig.towerShare());
        int n = 0;
        for (SkyBanks.Lobe l : SkyBanks.lobes(bank))
            n = cellBoxes(n, x + l.x(), z + l.z(), y + l.y(), 1.0, l.shape(), l.grow(), bank.strength(), 0.0F, l.shape(), look, limit, Float.MAX_VALUE, fast);
        Arrays.sort(order, 0, n);
        float[] out = new float[n * F];
        for (int k = 0; k < n; k++) {
            int o = k * F;
            System.arraycopy(scratch, (int) (order[k] & INDEX) * F, out, o, F);
            out[o] -= (float) x;
            // Heaped taller than the deck, its boxes with it (they stay a little flatter than cubes).
            out[o + 1] = (out[o + 1] - (float) y) * (float) io.github.rowena151.endoverhaul.config.SkyStormConfig.params().tall();
            out[o + 10] *= 1.4F;
            out[o + 2] -= (float) z;
        }
        return out;
    }

    /** Draws a bank's boxes without a cached mesh, its middle at (x, y, z) from the camera, each at {@code alpha} of its opacity. */
    static void drawBank(float[] boxes, float x, float y, float z, float churn, float heavePhase, float swellPhase, float alpha) {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] deck = puffs;
        puffs = boxes;
        alphaScale = alpha;
        try {
            for (int o = 0; o < boxes.length; o += F) cube(b, o, x, y, z, churn, heavePhase, swellPhase);
        } finally {
            puffs = deck;
            alphaScale = 1.0F;
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }

    private static void build(Minecraft mc, Vec3 cam, double time, double cx, double cz, int radius, float view, boolean fast, BreathDeck.Params p,
            boolean deck, java.util.List<net.minecraft.core.BlockPos> hearts) {
        readChips();
        double strength = strength(mc.level);
        double base = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        long seed = BreathDeck.mix(DomainSync.clientLayerX, DomainSync.clientLayerZ);
        double fastShare = EndOverhaulConfig.deckFastShare();
        // How stormy, 0 (the calm floor) .. 1 (full storm): sets the colours, the density and the churn. With no tide
        // to speak of (deckCalm at or near 1) the sky is simply as stormy as its strength.
        double span = 1 - p.calm();
        float storm = (float) (span < 0.05 ? strength : Mth.clamp((strength - p.calm()) / span, 0.0, 1.0));
        Look look = look(storm, strength, EndOverhaulConfig.deckTowerShare());
        // Only a close fog (a grove's haze, a storm's) pulls the deck in; the End's ordinary fog does not, so the deck
        // reads across the sky like vanilla's clouds and fades softly with distance instead.
        float fogEnd = RenderSystem.getShaderFogEnd();
        // (Over the veil a close fog is a sky bank's, round the eye only: the deck far below keeps its glow.)
        boolean overVeil = cam.y > io.github.rowena151.endoverhaul.config.SkyConfig.veilTop() && Starveil.over(cam.y) > 0;
        float limit = !overVeil && fogEnd < EndOverhaulConfig.deckFogNear() ? Math.min(view, Math.max(48.0F, fogEnd * 1.5F)) : view;
        double flashChance = EndOverhaulConfig.deckFlashChance();
        boolean camAbove = cam.y > base + BreathDeck.SHEET_Y;
        // Each cell's layers in the order the camera needs: from above base, sheet, towers; from below the reverse.
        // (Each cell's sheet colour and layer order are worked out with it below: from above a sheet is its top, lit a
        // little under the tower tops; from below the deck's dark base.)
        int n = 0;
        // Every cell to draw this build: the deck's (when the camera is by a domain) and the Hearts' breath.
        java.util.List<Job> jobs = new java.util.ArrayList<>();
        HeartClouds.Params hp = heartParams();
        double feed = EndOverhaulConfig.heartCloudFeed();
        // Cells farther across than this are left out (squared: no square root per cell).
        double keep2 = (double) (limit + 80) * (double) (limit + 80);
        double deckUp = (base - cam.y) * (base - cam.y) * 0.25;
        // The Hearts' cells have their own share of the cap (nearest kept), so many Hearts can't crowd out the deck and
        // the deck's many cells can't crowd out the Hearts.
        java.util.List<Job> heartJobs = new java.util.ArrayList<>();
        for (net.minecraft.core.BlockPos h : hearts) {
            long hs = HeartClouds.seed(h.getX(), h.getY(), h.getZ());
            boolean onDeck = deck && Math.hypot(h.getX() + 0.5 - cx, h.getZ() + 0.5 - cz) < radius;
            // a buried Heart (a Heart Hollow's) breathes over the surface above it, not over itself
            double hb = onDeck ? base : Math.max(h.getY(), surfaceOver(mc, h)) + EndOverhaulConfig.heartCloudHeight();
            // On the deck a Heart's breath is the deck's storm made heavier; elsewhere as thick as its density.
            double st = onDeck ? Math.min(1.0, strength + feed) : 0.3 + 0.6 * hp.density();
            double up = (hb - cam.y) * (hb - cam.y) * 0.25;
            for (int i = 0; i < hp.cells(); i++) {
                if (fast && BreathDeck.unit(BreathDeck.mix(hs, i), 9) >= fastShare) continue;
                BreathDeck.Cell c = HeartClouds.cell(hs, i, time, hp);
                if (c.weight() <= 0.01) continue;
                double wx = h.getX() + 0.5 + c.x() - cam.x, wz = h.getZ() + 0.5 + c.z() - cam.z;
                double near = wx * wx + wz * wz;
                if (near > keep2) continue;
                heartJobs.add(new Job(wx, wz, near, near + up, hb, c.weight(), c.shape(), HeartClouds.grow(c.life()), st, 0.0F, BreathDeck.mix(hs, i), -1, 0, 0));
            }
        }
        heartJobs.sort(BY_NEAR);
        int heartCap = EndOverhaulConfig.heartCloudJobCap();
        jobs.addAll(heartJobs.size() > heartCap ? heartJobs.subList(0, heartCap) : heartJobs);
        int deckCap = EndOverhaulConfig.deckJobCap();
        java.util.List<Job> deckJobs = new java.util.ArrayList<>();
        double cellsInView = 0;
        StormBreak.Sky sky = deck ? sky() : StormBreak.Sky.WHOLE;
        StormBreak.Params bp = DomainSkyConfig.params();
        if (deck) {
            double camR = Math.hypot(cam.x - cx, cam.z - cz), reach = limit + 120;
            int[] lanes = BreathDeck.lanes(camR, Math.atan2(cam.z - cz, cam.x - cx), reach, radius, p);
            int all = BreathDeck.cells(radius, p);
            double most = DomainSkyConfig.deckCrowd();
            double[] window = BreathDeck.lifeWindow(camR, reach, radius, p);
            for (int k = lanes[0]; k <= lanes[1] && deckJobs.size() < deckCap * 2; k++) {
                int i = all > 0 ? k % all : k;
                double life = BreathDeck.life(seed, i, time, p);
                if (life < window[0] - 1.0E-9 || life > window[1] + 1.0E-9) continue;
                if (fast && BreathDeck.unit(BreathDeck.mix(seed, i), 9) >= fastShare) continue; // Clouds: Fast draws fewer
                // Where the storm has come apart its cells are as few and thin as in calmer air, and gone at the last.
                double from = BreathDeck.radiusAt(life, radius, p), crowd = BreathDeck.uncrowd(seed, i, from, radius, most);
                if (crowd <= 0.01) continue;
                double whole = sky.whole() ? 1 : StormBreak.at(sky, from, radius, bp);
                BreathDeck.Cell c = BreathDeck.cell(seed, i, time, radius, strength * whole, p);
                double weight = c.weight() * crowd * StormBreak.weight(whole);
                if (weight <= 0.01) continue;
                double wx = cx + c.x() - cam.x, wz = cz + c.z() - cam.z;
                double near = wx * wx + wz * wz;
                if (near > keep2) continue;
                // Its growth (c.life() kept in grow), strength and glow are worked out once it is drawn.
                cellsInView += weight;
                deckJobs.add(new Job(wx, wz, near, near + deckUp, base, weight, c.shape(), c.life(), 0, 0.0F, BreathDeck.mix(seed, i), i, c.x(), c.z()));
            }
        }
        // Nearest first, so the chip cap below drops far cells, never the near deck (draw order is by each quad's key).
        // By the same distance the boxes sort by (a cell's height off the camera counts a quarter), so the early stop
        // below keeps exactly the boxes a full build would (Hearts off the deck sit at another height). The Hearts' few
        // cells are sorted; the deck's, all at one height (so nearest across is the same order), are taken from a heap as
        // the loop needs them, at most deckJobCap: it stops at the box budget after a few hundred out of thousands, and
        // sorting them all cost more than the rest of the cell list (weak spots 2026-12-18, w3-perf).
        jobs.sort(BY_ORDER);
        // The more cells in view, the nearer in they turn to fewer, bigger boxes, so the box budget reaches the whole sky
        // (in steps, so a cell more or less does not change them all).
        float lod = limit * (float) Mth.clamp(Math.round(Math.sqrt(EndOverhaulConfig.deckMaxPuffs() / (Math.max(1, cellsInView) * BOXES_A_CELL)) * 16) / 16.0, 0.25, 1.0);
        NearHeap deckHeap = new NearHeap(deckJobs, deckCap);
        // Only the nearest deckMaxBoxes chips are drawn, and the jobs run nearest first, so once a little more than that
        // many are made the rest would only be sorted and thrown away. At a domain's centre (the dragon's perch) every
        // cell in reach converges and the full set ran to ~385k chips a build, a stall of tens of ms several times a
        // second: the fight felt like low frames while the frame counter stayed high.
        int budget = (int) Math.min(INDEX - 1024, (double) EndOverhaulConfig.deckMaxPuffs() * EndOverhaulConfig.deckBuildHeadroom());
        for (int hi = 0;;) {
            Job next = deckHeap.peek(), job;
            if (hi < jobs.size() && (next == null || jobs.get(hi).order() <= next.order())) job = jobs.get(hi++);
            else if (next != null) job = deckHeap.poll();
            else break;
            if (n >= INDEX - 1024 || n >= budget) break; // a cell adds at most a few hundred chips
            double wx = job.wx(), wz = job.wz(), cb = job.base(), grow = job.grow(), cs = job.strength();
            float flash = job.flash();
            if (job.index() >= 0) {
                // A deck cell gathers as it leaves the rim and is at its fullest by a third of the way in.
                grow = Math.min(1.0, job.grow() * 3.0 + 0.1) * Math.min(1.0, (radius - Math.hypot(job.cellX(), job.cellZ())) / Math.max(1, p.rimFade()) + 0.15);
                // A Heart's breath feeds the deck round it: its cells there are heavier (V1-F).
                double fed = 0;
                for (net.minecraft.core.BlockPos h : hearts)
                    fed = Math.max(fed, HeartClouds.feed(Math.hypot(cx + job.cellX() - h.getX() - 0.5, cz + job.cellZ() - h.getZ() - 0.5), hp, feed));
                double dist = Math.hypot(job.cellX(), job.cellZ()), torn = StormBreak.rim(sky, dist, radius, bp);
                cs = Math.min(1.0, strength * StormBreak.at(sky, dist, radius, bp) + fed);
                // The hole's torn edge flickers, whatever the tide.
                flash = (float) BreathDeck.flash(seed, job.index(), time, Math.max(cs, torn), flashChance + DomainSkyConfig.edgeFlashChance() * torn);
                // The cloud over a coming strike lights up before the bolt leaves it.
                flash = Math.max(flash, StormGround.cloudGlow(wx + cam.x, wz + cam.z));
            }
            n = cellBoxes(n, wx, wz, cb - cam.y, job.weight(), job.shape(), grow, cs, flash, job.seed(), look, lod, limit, fast);
        }
        if (deck) n = wall(mc, cam, time, cx, cz, radius, limit, base, look.top(), look.bottom(), look.opacity(), strength, seed, fogEnd, p, n);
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
        // From over the Starveil (docs/22) the storm lies under it: whatever would stand through the sheet thins away.
        float over = Starveil.over(cam.y);
        int out = 0, deckSeen = 0, wallSeen = 0;
        for (int k = 0; k < n; k++) {
            int from = (int) (order[k] & INDEX) * F;
            boolean wall = scratch[from + 14] > 0;
            int rank = wall ? wallSeen++ - wallSkip : deckSeen++ - deckSkip;
            if (rank < 0) continue;
            System.arraycopy(scratch, from, puffs, out * F, F);
            if (over > 0) {
                int o = out * F;
                puffs[o + 7] *= 1 - over * (1 - underVeil(o, cam.y, wall));
                // seen through the cloud sea the boxes lose their light and shade: a violet glow, not a heap of blocks
                for (int c = 0; c < 3; c++) puffs[o + 4 + c] = Mth.lerp(over * 0.9F, puffs[o + 4 + c], VEILED[c]);
            }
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
