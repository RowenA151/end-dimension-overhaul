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
import io.github.rowena151.endoverhaul.domain.StormBreak;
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
 * second ({@link StormBoxes}, off the render thread: sorted far to near, faded with distance and at the fog's end) and glides with the drift in between; each
 * frame they are drawn. Visible from the ground, from outside the domain and from above; the particles in
 * {@link BreathLayer} add the close-up texture.
 *
 * <p>Rowen (2026-12-17) wanted vanilla-plus blocky clouds, see-through and layered, in the End's violet and green, and
 * (2026-12-24) as good as the Better Clouds mod's: every cloud is one billowing shape built of many small, plain,
 * see-through boxes lined up with the world ({@link io.github.rowena151.endoverhaul.domain.CloudForm}). Where many overlap
 * the cloud is solid; at its rim its single blocks show. Neighbours differ only as the light on the whole shape does.
 */
public final class BreathSky {
    private BreathSky() {}

    /** What the boxes wear where vanilla's own shader draws them (they are plain, but that shader asks for a texture). */
    static final net.minecraft.resources.ResourceLocation PLAIN = net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** Blocks the camera moves before the boxes are worked out again, and how much farther it may go while that is done. */
    private static final double MOVE_REBUILD = 8.0, MOVE_LATE = 6.0;
    /** Game ticks past {@code deckRebuildTicks} the shown boxes may glide on while the next are worked out. */
    private static final double TICKS_LATE = 4;

    static final int F = StormBoxes.F;
    /** The boxes being shown (see {@link StormBoxes#puffs}); {@link #drawBank} puts a bank's here while it draws. */
    private static float[] puffs = new float[0];
    private static int puffCount;
    /** The build being shown, and the one the next goes into. */
    private static StormBoxes shown = new StormBoxes(), spare = new StormBoxes();
    /** The build under way in {@link #spare}; null for none. */
    @javax.annotation.Nullable
    private static java.util.concurrent.CompletableFuture<Long> pending;
    /** Set on leaving a world: what is shown, or being built, belongs to it. */
    private static boolean forget;
    /**
     * Where the boxes are worked out: a thread of its own, so a busy world (chunks being made and meshed on the game's
     * own workers) never holds the storm up.
     */
    private static final java.util.concurrent.ExecutorService BUILDER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "End storm builder");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    /** The glow inside a lit cloud. Client render constant, as the colours of {@link StormBoxes}. */
    private static final float[] GLOW = {0.86F, 0.76F, 0.98F};

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BreathSky::render);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> tickSky());
        PackPass.replay(BreathSky::render); // under a shader pack: after it (client/PackPass)
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            StormBoxes.forget();
            forget = true;
            DeckMesh.release();
            CloudLight.release();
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
    /** How the storm stood when the phase it is in began, and that phase; null: no domain in view. */
    private static StormBreak.Sky phaseFrom = StormBreak.Sky.WHOLE;
    private static DomainSync.Storm phaseOf;
    private static long skyOf;

    /**
     * Follows the storm's hole once a tick: where it stands by the clock for a domain that just came into view, and on from
     * where it was seen to stand when its dragon dies or rises while it is still gathering or breaking.
     */
    private static void tickSky() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || DomainSync.clientLayerRadius <= 0) {
            shownSky = StormBreak.Sky.WHOLE;
            phaseOf = null;
            return;
        }
        DomainSync.Storm s = DomainSync.clientStorm;
        long of = BreathDeck.mix(DomainSync.clientLayerX, DomainSync.clientLayerZ);
        double elapsed = mc.level.getGameTime() - s.since();
        if (phaseOf == null || of != skyOf) {
            // A storm that has only begun to gather had no scraps in view to start from.
            phaseFrom = s.phase() == StormBreak.Phase.GATHERING ? new StormBreak.Sky(1, 0) : StormBreak.Sky.WHOLE;
        } else if (!s.equals(phaseOf)) phaseFrom = shownSky;
        phaseOf = s;
        skyOf = of;
        shownSky = StormBreak.sky(s.phase(), elapsed, DomainSkyConfig.params(), phaseFrom);
    }

    /**
     * How the End's clouds are drawn: a storm is part of the End, so in there they show whatever the Clouds setting says (Off
     * draws them as Fancy does), unless {@code domain.followCloudsSetting} is on. Never below 4 chunks of view, as vanilla's.
     * Not {@code Options.getCloudsType()}: an Iris shader pack that draws its own clouds turns that to Off (Complementary, BSL
     * and most real packs do). Distant Horizons turns the setting itself Off when it starts, so with it Off never counts.
     */
    static CloudStatus clouds(Minecraft mc) {
        return clouds(mc.options.cloudStatus().get(), mc.options.getEffectiveRenderDistance(), mc.level != null && mc.level.dimension() == Level.END,
                EndOverhaulConfig.followCloudsSetting(), FarLand.present());
    }

    static CloudStatus clouds(CloudStatus set, int renderDistance, boolean end, boolean follow, boolean farLand) {
        if (renderDistance < 4) return CloudStatus.OFF;
        return set == CloudStatus.OFF && (end && !follow || farLand) ? CloudStatus.FANCY : set;
    }

    private static boolean shown(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.END && DomainSync.clientLayerRadius > 0 && EndOverhaulConfig.deck()
                && clouds(mc) != CloudStatus.OFF;
    }

    /** How far the deck rises over the tide's height at this strength, blocks (its towers' tops). */
    static double thickness(double strength) {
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
    /** Nanoseconds the last rebuild took, on whichever thread it ran (the timing log reports them). */
    private static long buildNanos;
    /** Nanoseconds the last frame spent building its boxes on the CPU (none with the cached mesh, which only draws). */
    private static long boxNanos;
    /** Nanoseconds the last rebuild's mesh took to go to the graphics card. */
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
        // From the deep layer the clouds are lost in its fog; those of a Heart set down in it still show, alone.
        double left = DeepVeil.cloudsLeft(cam.y);
        boolean deep = left <= 0;
        if (deep) {
            deck = false;
            hearts = hearts.stream().filter(h -> h.getY() < io.github.rowena151.endoverhaul.config.UnderConfig.veilBottom()).toList();
            if (hearts.isEmpty()) return;
            left = 1;
        }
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
        if (forget) {
            finish();
            shown.scene = spare.scene = null;
            forget = false;
        }
        if (pending != null && pending.isDone()) take();
        // The shown boxes glide on while the next are worked out on their own thread. Only when they are of no use here
        // (the first build, a jump, a domain come back into view) does the frame wait for the new ones.
        for (int i = 0; i < 2 && !fits(cam, time); i++) {
            if (pending == null) pending = start(scene(mc, cam, time, cx, cz, radius, view, fast, p, deck, hearts, key, cached));
            take();
        }
        StormBoxes.Scene was = shown.scene;
        // On the deck's own clock, so more often in a storm: a flash's glow is baked into each build and lasts only about
        // ten of its ticks, and the drift has to be put right before a snap shows.
        if (pending == null && (key != was.key() || time - was.time() >= EndOverhaulConfig.deckRebuildTicks()
                || cam.distanceToSqr(was.cam()) > MOVE_REBUILD * MOVE_REBUILD || above != shown.above)) {
            pending = start(scene(mc, cam, time, cx, cz, radius, view, fast, p, deck, hearts, key, cached));
            if (!EndOverhaulConfig.deckOffThread()) take();
        }
        if (puffCount == 0 || deep && shown.scene.deck()) return; // on the way down the domain's clouds never flash back while the Heart's alone are worked out
        if (throughVeil(mc, cam.y) <= 0) return; // in the thick of the veil; the boxes are still worked out, to be there on the way out
        // Between builds every puff glides with the drift where the camera is: the cells in view all move very
        // nearly that way, and a build is never more than a few ticks old.
        double[] drift = deck ? BreathDeck.drift(cam.x - cx, cam.z - cz, radius, p) : new double[] {0, 0};
        StormBoxes.Scene built = shown.scene;
        double dt = time - built.time(), builtX = built.cam().x, builtY = built.cam().y, builtZ = built.cam().z;
        float ox = (float) (builtX - cam.x + drift[0] * dt), oy = (float) (builtY - cam.y), oz = (float) (builtZ - cam.z + drift[1] * dt);
        // A storm churns: its puffs heave and swell; calm air hardly moves. Two phases at fixed rates, each wrapped to a
        // whole turn in double first, so they stay smooth however old the world is.
        float churn = churn(shown.storm);
        float heavePhase = (float) ((time * 0.04) % (Math.PI * 2)), swellPhase = (float) ((time * 0.052) % (Math.PI * 2));
        // This stage runs with the camera's rotation already on the model-view matrix: positions are camera-relative.
        // With an Iris shader pack drawing the world the bound target is the pack's own and its programs stand in for
        // vanilla's, so the layer below comes out empty (the deck vanished): the boxes are then drawn straight over the
        // world, each at the layer's opacity (a little denser where they overlap).
        if (DeckMesh.shaderPackInUse() && !PackPass.replaying()) {
            drawDirect(mc, ox, oy, oz, churn, heavePhase, swellPhase, cam, built.cam(), left);
            return;
        }
        // The boxes are drawn into a layer of their own first (with the world's depth, so the ground still hides them), far
        // to near and all of them, so they add up to how thick the cloud is; then once more for their depth alone, which
        // CloudLight needs. The layer is then laid over the world.
        int target = beginLayer(mc);
        // A far wall mass is fixed in the world (no drift) and was pulled in toward the camera: it moves with the camera
        // only by its pull, so it keeps its true bearing between builds instead of swimming like something near.
        float mx = (float) (builtX - cam.x), my = (float) (builtY - cam.y), mz = (float) (builtZ - cam.z);
        boolean drawn = cached && DeckMesh.draw(ox, oy, oz, mx, my, mz, churn, heavePhase, swellPhase, false)
                && DeckMesh.draw(ox, oy, oz, mx, my, mz, churn, heavePhase, swellPhase, true);
        boxNanos = 0;
        if (!drawn) {
            // Without the cached mesh: the same boxes built again this frame.
            long g0 = System.nanoTime();
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < puffCount; i++) {
                int o = i * F;
                float pull = puffs[o + StormBoxes.PULL];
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
        float op = (float) (EndOverhaulConfig.deckCloudOpacity() * throughVeil(mc, cam.y) * left);
        layLayer(mc, target, drawn ? op : 0.0F);
    }

    /**
     * How much of the storm the Starveil lets through: dimmed from over it, nothing in the thick of its band. By the eye's height, so it
     * changes with every frame; the boxes are only worked out every few ticks, and coming nearer by those it stood there in jerks. The breath of
     * Hearts alone, set down that high, is not behind the veil but in it.
     */
    private static double throughVeil(Minecraft mc, double y) {
        return (1 - Starveil.over(y) * (1 - io.github.rowena151.endoverhaul.config.SkyConfig.veilStormShow())) 
                * (shown.scene != null && shown.scene.deck() ? 1 - Starveil.band(mc.gameRenderer.getMainCamera()) : 1);
    }

    /** Whether the shown boxes can be drawn from here now: they hold every face the camera may see within a short move. */
    private static boolean fits(Vec3 cam, double time) {
        StormBoxes.Scene s = shown.scene;
        double far = MOVE_REBUILD + MOVE_LATE;
        return s != null && time >= s.time() && time - s.time() <= shownTicks() && cam.distanceToSqr(s.cam()) <= far * far;
    }

    /** The most ticks of the deck's clock (which a Dragon Storm quickens) one build is shown for. */
    private static double shownTicks() {
        return (EndOverhaulConfig.deckRebuildTicks() + TICKS_LATE) * WeatherClient.deckRate();
    }

    /** All a build needs from the game, as it is now. */
    private static StormBoxes.Scene scene(Minecraft mc, Vec3 cam, double time, double cx, double cz, int radius, float view, boolean fast, BreathDeck.Params p,
            boolean deck, java.util.List<net.minecraft.core.BlockPos> hearts, long key, boolean cached) {
        float margin = 0;
        if (cached) {
            // How far a box may move against the camera while it is shown: the camera's own move, and the drift over the
            // ticks between rebuilds (twice over, for the drift's change across the camera's move).
            double[] d = deck ? BreathDeck.drift(cam.x - cx, cam.z - cz, radius, p) : new double[] {0, 0};
            margin = (float) (MOVE_REBUILD + MOVE_LATE + 1.0 + 2.0 * Math.hypot(d[0], d[1]) * shownTicks());
        }
        int[] ground = new int[hearts.size()];
        for (int i = 0; i < ground.length; i++) ground[i] = surfaceOver(mc, hearts.get(i));
        return new StormBoxes.Scene(cam, time, cx, cz, radius, view, fast, p, deck, hearts, ground, strength(mc.level),
                BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude), BreathDeck.mix(DomainSync.clientLayerX, DomainSync.clientLayerZ),
                reach(cam, view), Starveil.fogWithout(), RenderSystem.getShaderFogColor().clone(), mc.gameRenderer.getDepthFar(), Starveil.over(cam.y), sky(), StormGround.strikes(),
                mc.level.getGameTime(), key, margin);
    }

    /** How far the last build drew, when and from where. */
    private static float lastReach;
    private static long reachNanos;
    private static Vec3 reachFrom = Vec3.ZERO;

    /** How far the next build draws: eased in time, but at once after a pause or a jump. */
    private static float reach(Vec3 cam, float view) {
        float want = StormBoxes.reach(view, Starveil.fogWithout(), EndOverhaulConfig.deckFogNear(), Starveil.over(cam.y));
        long now = System.nanoTime();
        double seconds = (now - reachNanos) / 1.0E9;
        lastReach = lastReach <= 0 || seconds > 1 || cam.distanceToSqr(reachFrom) > 48 * 48 ? want : StormBoxes.ease(lastReach, want, seconds);
        reachNanos = now;
        reachFrom = cam;
        return lastReach;
    }

    /** Starts working out {@code scene}'s boxes; gives the nanoseconds it took. */
    private static java.util.concurrent.CompletableFuture<Long> start(StormBoxes.Scene scene) {
        StormBoxes into = spare;
        java.util.function.Supplier<Long> build = () -> {
            long t0 = System.nanoTime();
            into.build(scene);
            return System.nanoTime() - t0;
        };
        return EndOverhaulConfig.deckOffThread() ? java.util.concurrent.CompletableFuture.supplyAsync(build, BUILDER)
                : java.util.concurrent.CompletableFuture.completedFuture(build.get());
    }

    /** Waits for the build under way, if any, and lets it go. */
    private static void finish() {
        if (pending == null) return;
        pending.join();
        pending = null;
        DeckMesh.Mesh m = spare.takeMesh();
        if (m != null) m.close();
    }

    /** Shows the build under way (waiting for it if it is not done yet). */
    private static void take() {
        buildNanos = pending.join();
        pending = null;
        StormBoxes made = spare;
        spare = shown;
        shown = made;
        puffs = made.puffs;
        puffCount = made.count;
        long u0 = System.nanoTime();
        DeckMesh.show(made.takeMesh());
        uploadNanos = System.nanoTime() - u0;
        buildCount++;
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
        CloudLight.keep(target, w, h, main.isStencilEnabled());
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, layer.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        layer.bindWrite(true);
        CloudLight.open();
        RenderSystem.enableBlend();
        // Colour blends over what is behind (so the layer holds colour times coverage); coverage adds up in alpha.
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PLAIN);
        return target;
    }

    /** Lays the clouds' layer over {@code target} at one opacity and puts the drawing state back. */
    static void layLayer(Minecraft mc, int target, float op) {
        layLayer(mc, target, op, 0, 1);
    }

    /** {@link #layLayer} with land up to half {@code shows} blocks off seen through it ({@link CloudLight#lay}). */
    static void layLayer(Minecraft mc, int target, float op, float shows, float left) {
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
        if (op <= 0 || !CloudLight.lay(layer, op, shows, left)) layPlain(layer, op);
        afterLayer();
        if (op > 0.5F) WaitingLight.behind(target, layer);
    }

    /** The colours of {@code layer} over the bound target as they are, with the blending that is set. */
    static void layPlain(RenderTarget layer, float op) {
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, 1, 0, 1, -1, 1), VertexSorting.ORTHOGRAPHIC_Z);
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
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
    }

    static void afterLayer() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** Every box's opacity is scaled by this as it is written ({@link #drawDirect}; 1 when drawn into the layer). */
    private static float alphaScale = 1.0F;
    /** Boxes nearer to the eye than this many blocks thin away, as in the {@code storm_deck} shader ({@link #drawBank}; 0 for the deck's own). */
    private static float clearing;

    /** The shader-pack path: the same boxes, built this frame, drawn over the world at {@code deckCloudOpacity} each. */
    private static void drawDirect(Minecraft mc, float ox, float oy, float oz, float churn, float heavePhase, float swellPhase, Vec3 cam, Vec3 built, double left) {
        float mx = (float) (built.x - cam.x), my = (float) (built.y - cam.y), mz = (float) (built.z - cam.z);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PLAIN);
        long g0 = System.nanoTime();
        alphaScale = (float) (EndOverhaulConfig.deckCloudOpacity() * throughVeil(mc, cam.y) * left);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        try {
            for (int i = 0; i < puffCount; i++) {
                int o = i * F;
                float pull = puffs[o + StormBoxes.PULL];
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

    /** How much the puffs of a sky as stormy as {@code storm} heave and swell: a storm churns, calm air hardly moves. */
    static float churn(double storm) {
        return (float) (EndOverhaulConfig.deckChurn() * (0.15 + 0.85 * storm));
    }

    /** Box {@code o}'s colour on face {@code face} of {@link DeckMesh} (top, bottom, +x, -x, +z, -z), lit as {@link #cube} lights it. */
    static void faceColour(float[] puffs, int o, int face, float[] out) {
        float glow = puffs[o + StormBoxes.GLOW];
        for (int c = 0; c < 3; c++) {
            float own = puffs[o + StormBoxes.COLOUR + c];
            out[c] = Math.min(1.0F, (own + (GLOW[c] - own) * glow) * FACE[face]);
        }
    }

    /** The clouds' own layer (see {@link #render}), the size of the window. */
    private static RenderTarget layer;

    /**
     * Light on a box's faces (top, bottom, +x, -x, +z, -z): just enough that a block reads as a block, a little more on the
     * sides turned to the End's light in the south-east. What makes the cloud's shape is each box's own light.
     */
    private static final float[] FACE = {1.0F, 0.86F, 0.97F, 0.90F, 0.95F, 0.88F};

    /**
     * One see-through box lined up with the world's axes (Rowen, 2026-12-17: Minecraft is a cube game, as Better Clouds'
     * clouds are). Only the faces turned to the camera are drawn: a box is convex, so they never overlap on screen.
     */
    private static void cube(BufferBuilder b, int o, float ox, float oy, float oz, float churn, float heavePhase, float swellPhase) {
        float phase = puffs[o + StormBoxes.PHASE], r0 = puffs[o + StormBoxes.WIDE];
        float heave = Mth.sin(heavePhase + phase) * churn, swell = 1.0F + 0.5F * churn * Mth.sin(swellPhase + phase * 1.7F);
        float x = puffs[o] + ox, y = puffs[o + 1] + oy + heave * r0, z = puffs[o + 2] + oz;
        float hx = r0 * swell, hy = puffs[o + StormBoxes.TALL] * swell;
        // A box the camera is in (or nearly) thins away, so a body is never a wall in the face.
        float d = (float) Math.sqrt(x * x + y * y + z * z);
        float near = Mth.clamp((d - hx) / (hx * 5), 0.0F, 1.0F);
        if (clearing > 0) {
            float t = Mth.clamp((d / clearing - 0.25F) / 0.75F, 0.0F, 1.0F);
            near *= t * t * (3 - 2 * t);
        }
        float a = puffs[o + StormBoxes.ALPHA] * near * alphaScale;
        if (a < 0.01F) return;
        float x0 = x - hx, x1 = x + hx, y0 = y - hy, y1 = y + hy, z0 = z - hx, z1 = z + hx;
        // The camera is at the origin: a face is seen when the camera is on its outer side.
        if (y1 < 0) face(b, o, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, a);
        else if (y0 > 0) face(b, o, 1, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, a);
        if (x1 < 0) face(b, o, 2, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, a);
        else if (x0 > 0) face(b, o, 3, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, a);
        if (z1 < 0) face(b, o, 4, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, a);
        else if (z0 > 0) face(b, o, 5, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, a);
    }

    private static final float[] FACE_COLOUR = new float[3];

    private static void face(BufferBuilder b, int o, int face, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx,
            float dy, float dz, float a) {
        faceColour(puffs, o, face, FACE_COLOUR);
        float cr = FACE_COLOUR[0], cg = FACE_COLOUR[1], cb = FACE_COLOUR[2];
        b.addVertex(ax, ay, az).setUv(0, 1).setColor(cr, cg, cb, a);
        b.addVertex(bx, by, bz).setUv(0, 0).setColor(cr, cg, cb, a);
        b.addVertex(cx, cy, cz).setUv(1, 0).setColor(cr, cg, cb, a);
        b.addVertex(dx, dy, dz).setUv(1, 1).setColor(cr, cg, cb, a);
    }

    static HeartClouds.Params heartParams() {
        return new HeartClouds.Params(EndOverhaulConfig.heartCloudRadius(), EndOverhaulConfig.heartCloudCells(), EndOverhaulConfig.heartCloudCycle(),
                EndOverhaulConfig.heartCloudDensity());
    }

    /** The top of the ground over a Heart (its own y where the chunk isn't loaded). */
    private static int surfaceOver(Minecraft mc, net.minecraft.core.BlockPos h) {
        if (mc.level == null || !mc.level.hasChunk(h.getX() >> 4, h.getZ() >> 4)) return h.getY();
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(mc.level, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, h.getX(), h.getZ());
    }

    /** The placed Hearts breathing within {@code reach} of the camera (V1-F, from {@link HeartSync}); none where clouds are off ({@link #clouds}). */
    private static java.util.List<net.minecraft.core.BlockPos> heartsNear(Minecraft mc, Vec3 cam, double reach) {
        HeartSync.Hearts h = HeartSync.clientHearts;
        if (mc.level == null || h.positions().length == 0 || !EndOverhaulConfig.heartClouds() || clouds(mc) == CloudStatus.OFF
                || !h.dimension().equals(mc.level.dimension().location().toString())) return java.util.List.of();
        java.util.List<net.minecraft.core.BlockPos> out = new java.util.ArrayList<>();
        for (net.minecraft.core.BlockPos p : h.list())
            if (Math.hypot(p.getX() + 0.5 - cam.x, p.getZ() + 0.5 - cam.z) < reach) out.add(p);
        return out;
    }

    /** Draws a bank's boxes without a cached mesh, its middle at (x, y, z) from the camera, each at {@code alpha} of its opacity and thinning away within {@code clear} blocks of it. */
    static void drawBank(float[] boxes, float x, float y, float z, float churn, float heavePhase, float swellPhase, float alpha, float clear) {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] deck = puffs;
        puffs = boxes;
        alphaScale = alpha;
        clearing = clear;
        try {
            for (int o = 0; o < boxes.length; o += F) cube(b, o, x, y, z, churn, heavePhase, swellPhase);
        } finally {
            puffs = deck;
            alphaScale = 1.0F;
            clearing = 0;
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }
}
