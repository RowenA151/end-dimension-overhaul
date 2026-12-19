package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import io.github.rowena151.endoverhaul.sky.SkyMath;
import io.github.rowena151.endoverhaul.sky.SkyStars;
import io.github.rowena151.endoverhaul.sky.SkySync;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import com.mojang.blaze3d.platform.GlStateManager;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The network in the Overworld night sky (docs/06): every Rift Gate is one star, drawn just after vanilla's sky, fading
 * with daylight and rain like the stars, from the camera's own position × the Overworld-to-End scale. Gates close
 * together are one larger, brighter star, and nearby stars are joined into constellations ({@link SkyStars}); where a
 * star sits and its colour come from the pure {@link SkyMath}; this class only draws them: one plain glow per star,
 * its size, brightness and colour the only things that differ. To the naked eye the stars are faint
 * ({@code sky.nakedEyeBrightness}) and reach {@code sky.eyeRange}; a spyglass shows them clearly and further
 * ({@code sky.spyglassRange}, the Amethyst Spyglass {@code sky.amethystSpyglassRange}), fading out toward that range.
 * Names only through a spyglass carrying First-sight: the stars in its view are named, and holding on one reads its
 * distance (and scans it, so a Name Tag in the other hand names it).
 */
public final class SkyRenderer {
    private SkyRenderer() {}

    private static SkySync.Graph cachedGraph;
    private static double cachedX = Double.NaN, cachedZ = Double.NaN;
    private static List<SkyMath.Light> cached = List.of();
    private static int spyTicks;
    private static SkyMath.Light spied;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SkyRenderer::render);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> spyglass());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            SkySync.clientGraph = SkySync.Graph.EMPTY;
            cachedGraph = null;
            cached = List.of();
            spied = null;
            SkySync.clientKnown = io.github.rowena151.endoverhaul.sky.SkyLore.Known.EMPTY;
        });
    }

    /**
     * The stars as seen from the camera at Overworld (x, z); recomputed when the graph changes or the viewer has moved
     * far enough (a hundredth of the halfway distance, in End blocks) for a star to shift visibly. The gates were merged
     * into stars in world space once per graph ({@link SkySync.Graph#stars}), so here each star stands alone.
     */
    static List<SkyMath.Light> lights(double camX, double camZ) { // package: the dev tour aims at one
        SkySync.Graph g = SkySync.clientGraph;
        // Through a spyglass further, through an Amethyst Spyglass further still and one kind.
        Lens lens = lens();
        double ex = camX * g.viewerScale(), ez = camZ * g.viewerScale();
        if (g == cachedGraph && lens.equals(cachedLens) && Math.hypot(ex - cachedX, ez - cachedZ) < g.halfway() / 100.0) return cached;
        // The glass keeps every naked-eye star as it is and only adds stars further out, and hides other kinds: no star
        // ever moves when a spyglass is held or raised (the stars are the same either way, only more of them).
        List<SkyGraph.Node> stars = g.stars().stars();
        List<SkyGraph.Node> nodes = lens.kind == null ? stars : stars.stream().filter(n -> n.kind() == lens.kind).toList();
        cached = SkyMath.lights(nodes, ex, ez, g.halfway(), g.latticeHalfway(), horizon(g, lens), 0);
        cachedGraph = g;
        cachedLens = lens;
        cachedX = ex;
        cachedZ = ez;
        return cached;
    }

    /** Index of each star by its id in the graph's star list, for the constellation lines (rebuilt with the graph). */
    private static it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap starIndex = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    private static SkyStars.Sky starIndexOf;

    private static it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap starIndex(SkyStars.Sky sky) {
        if (sky != starIndexOf) {
            var m = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap(sky.stars().size());
            m.defaultReturnValue(-1);
            for (int i = 0; i < sky.stars().size(); i++) m.put(sky.stars().get(i).id(), i);
            starIndex = m;
            starIndexOf = sky;
        }
        return starIndex;
    }

    /**
     * Where each light stands in the cached list of lights, by id, for the constellation lines: rebuilt only when that
     * list is (not every frame).
     */
    private static it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap shownIndex = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    private static List<SkyMath.Light> shownOf;

    private static it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap shown(List<SkyMath.Light> lights) {
        if (lights != shownOf) {
            var m = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap(lights.size());
            m.defaultReturnValue(-1);
            for (int i = 0; i < lights.size(); i++) m.put(lights.get(i).id(), i);
            shownIndex = m;
            shownOf = lights;
        }
        return shownIndex;
    }

    /**
     * The lights where they are seen from the camera this frame. The merged list is only rebuilt now and then (as the
     * viewer moves); each light's direction follows the camera every frame, so the sky glides instead of stepping.
     */
    static List<SkyMath.Light> seen(List<SkyMath.Light> lights, double camX, double camZ) {
        double s = SkySync.clientGraph.viewerScale(), ex = camX * s, ez = camZ * s;
        List<SkyMath.Light> out = new java.util.ArrayList<>(lights.size());
        for (SkyMath.Light l : lights) out.add(l.seenFrom(ex, ez));
        return out;
    }

    /**
     * How the sky is being looked at: plainly, with a spyglass ({@code glass}), or with an Amethyst Spyglass
     * ({@code amethyst}) set to a kind (null: all).
     */
    private record Lens(boolean glass, boolean amethyst, @javax.annotation.Nullable SkyGraph.Kind kind) {}

    private static final Lens PLAIN = new Lens(false, false, null), GLASS = new Lens(true, false, null);
    private static Lens cachedLens = PLAIN;

    /**
     * Held, not only raised: the lights sit where the glass reads them, so a light aimed at by eye is still there when the
     * glass goes up (it only gets brighter). Any item that scopes counts as a spyglass while it is raised.
     */
    private static Lens lens() {
        var p = Minecraft.getInstance().player;
        if (p == null) return PLAIN;
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            var stack = p.getItemInHand(hand);
            if (stack.getItem() instanceof io.github.rowena151.endoverhaul.item.AmethystSpyglassItem)
                return new Lens(true, true, io.github.rowena151.endoverhaul.item.AmethystSpyglassItem.filter(stack));
        }
        for (var hand : net.minecraft.world.InteractionHand.values())
            if (p.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.SpyglassItem) return GLASS;
        // Nothing in hand: Spyglass Improvements' hotkey zooms from a glass worn in a Curios slot (which counts as held,
        // so the lights stay put when Z goes down), or in creative from nothing at all.
        var glass = p.isScoping() ? io.github.rowena151.endoverhaul.sky.Spyglasses.zoomed(p) : io.github.rowena151.endoverhaul.sky.Spyglasses.wornForRange(p);
        if (glass.getItem() instanceof io.github.rowena151.endoverhaul.item.AmethystSpyglassItem)
            return new Lens(true, true, io.github.rowena151.endoverhaul.item.AmethystSpyglassItem.filter(glass));
        return !glass.isEmpty() || p.isScoping() ? GLASS : PLAIN;
    }

    /** How far the lights reach through {@code lens}, in halfway units ({@link SkyMath#horizon}). */
    private static double horizon(SkySync.Graph g, Lens lens) {
        double range = lens.amethyst ? g.amethystRange() : lens.glass ? g.spyglassRange() : g.eyeRange();
        return SkyMath.horizon(range, g.halfway());
    }

    /** Whether vanilla would show stars here: the Overworld's normal sky, no fog wall, nothing in the eyes. */
    private static boolean skyShown(Minecraft mc, net.minecraft.client.Camera camera) {
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) return false;
        if (mc.level.effects().skyType() != DimensionSpecialEffects.SkyType.NORMAL) return false;
        var pos = camera.getPosition();
        if (mc.level.effects().isFoggyAt((int) Math.floor(pos.x), (int) Math.floor(pos.z)) || mc.gui.getBossOverlay().shouldCreateWorldFog())
            return false;
        FogType fluid = camera.getFluidInCamera();
        if (fluid == FogType.LAVA || fluid == FogType.POWDER_SNOW) return false;
        return !(camera.getEntity() instanceof LivingEntity l && (l.hasEffect(MobEffects.BLINDNESS) || l.hasEffect(MobEffects.DARKNESS)));
    }

    /** Ticks the view has been through a spyglass (names fade in over the first few). */
    private static int scopedTicks;

    /**
     * How zoomed the view is, from the projection itself (so vanilla's spyglass and any zoom mod's agree): 1 at a 70°
     * field of view, smaller zoomed in.
     */
    static float zoom(Matrix4f projection) {
        float tanHalf = 1.0F / Math.max(1.0E-4F, projection.m11());
        return tanHalf / (float) Math.tan(Math.toRadians(35));
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (SkySync.clientGraph.nodes().isEmpty() || !skyShown(mc, e.getCamera())) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float bright = SkyMath.brightness(mc.level.getStarBrightness(partial), mc.level.getRainLevel(partial));
        if (bright <= 0.01F) return;
        var cam = e.getCamera().getPosition();
        List<SkyMath.Light> base = lights(cam.x, cam.z);
        if (base.isEmpty()) return;
        List<SkyMath.Light> lights = seen(base, cam.x, cam.z);
        boolean scoped = mc.player != null && mc.player.isScoping();
        // To the naked eye the stars are faint; through a glass they are clear.
        bright *= scoped ? 1.0F : (float) EndOverhaulConfig.skyNakedEyeBrightness();
        if (bright <= 0.002F) return;
        SkySync.Graph graph = SkySync.clientGraph;
        double horizon = horizon(graph, cachedLens), fade = graph.rangeFade();
        boolean sight = mc.player != null && io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.firstSight(mc.player);
        float zoom = zoom(e.getProjectionMatrix());
        // Through a spyglass (and further still with a zoom mod) a star would swell to a blot filling the glass: keep it
        // nearly a point, shrinking with the zoom. Only sizes change with the zoom, never where anything is.
        float scale = (float) EndOverhaulConfig.skyLightScale() * Mth.clamp(zoom * 3.3F, 0.1F, 1.0F);
        double near = EndOverhaulConfig.skyStarNear();
        double growth = EndOverhaulConfig.skyStarGrowth();
        int growMax = EndOverhaulConfig.skyStarGrowthMax();
        float lines = (float) (scoped ? EndOverhaulConfig.skyFigureScopedLines() : EndOverhaulConfig.skyFigureLines());
        double time = mc.level.getGameTime() + partial;
        Matrix4f pose = e.getModelViewMatrix();
        RenderSystem.enableBlend();
        // Additive colour, but leave the framebuffer's alpha alone (shader packs and screenshots read it).
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        // The constellations: a faint line from each star to the one it is joined to, when both are up.
        SkyStars.Sky sky = SkySync.clientGraph.stars();
        var index = starIndex(sky);
        // Position of each shown light by id: seen() keeps the order of the cached list, so it holds for this frame too.
        var shown = shown(base);
        float lineWidth = 0.045F * Mth.clamp(zoom * 3.3F, 0.35F, 1.0F);
        if (lines > 0)
            for (SkyMath.Light l : lights) {
                int i = index.get(l.id());
                if (i < 0 || sky.links()[i] < 0) continue;
                int k = shown.get(sky.stars().get(sky.links()[i]).id());
                if (k < 0) continue;
                SkyMath.Light t = lights.get(k);
                float[] c = SkyMath.colour(l.kind(), l.tint());
                boolean held = spied != null && (spied.id() == l.id() || spied.id() == t.id());
                float a = bright * c[3] * Math.min(SkyMath.nearness(l.reach(), near), SkyMath.nearness(t.reach(), near)) * lines * (held ? 1.8F : 1.0F)
                        * Math.min(SkyMath.rangeFade(l.reach(), horizon, fade), SkyMath.rangeFade(t.reach(), horizon, fade));
                SkyDraw.line(b, pose, l.dir().x(), l.dir().y(), l.dir().z(), t.dir().x(), t.dir().y(), t.dir().z(), lineWidth * (held ? 1.4F : 1.0F), c, a);
            }
        for (SkyMath.Light l : lights) {
            float[] c = SkyMath.colour(l.kind(), l.tint());
            float grow = SkyMath.grow(l.count(), growth, growMax);
            // One gate is a quiet star; a knot of them is larger and brighter (alpha tops out at full).
            float a = bright * c[3] * SkyMath.nearness(l.reach(), near) * Math.min(1.0F, 0.9F * grow) * SkyMath.rangeFade(l.reach(), horizon, fade);
            if (a <= 0.001F) continue;
            if (l.flicker()) {
                // Each loose light stutters on its own phase, seeded from where it is.
                double p = (l.seed() & 0xffff) / 65536.0 * Math.PI * 2;
                a *= 0.35F + 0.65F * (float) Math.abs(Math.sin(time * 0.31 + p) * Math.sin(time * 0.07 + p * 3));
            }
            float r = SkyMath.size(l.kind(), grow, scale) * 0.7F;
            float tw = 0.85F + 0.15F * (float) Math.sin(time * 0.09 + (l.seed() & 0xff));
            SkyMath.Dir d = l.dir();
            SkyDraw.glow(b, pose, d.x(), d.y(), d.z(), r * 3.0F, c, a * 0.22F * tw, 10);
            SkyDraw.glow(b, pose, d.x(), d.y(), d.z(), r, c, a * tw, 8);
            SkyDraw.glow(b, pose, d.x(), d.y(), d.z(), r * 0.4F, WHITE, a * 0.9F, 6);
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        // Names only through a glass that carries First-sight.
        if (scoped && sight) names(e, lights, bright, zoom, growth, growMax, horizon, fade);
    }

    private static final float[] WHITE = {1.0F, 0.97F, 0.92F};

    /** Through a First-sight spyglass, the stars in view are named under them, fading in; the one held on most. */
    private static void names(RenderLevelStageEvent e, List<SkyMath.Light> lights, float bright, float zoom, double growth, int growMax, double horizon,
            double fade) {
        Minecraft mc = Minecraft.getInstance();
        var look = mc.player.getViewVector(1.0F);
        SkyMath.Dir view = new SkyMath.Dir(look.x, look.y, look.z);
        double cone = Math.atan(zoom * Math.tan(Math.toRadians(35)));
        float in = Mth.clamp(scopedTicks / 12.0F, 0.0F, 1.0F);
        var buffers = mc.renderBuffers().bufferSource();
        for (SkyMath.Light l : lights) {
            double off = view.angleTo(l.dir());
            if (off > cone) continue;
            boolean held = spied != null && spied.seed() == l.seed();
            float a = bright * in * (held ? 0.95F : 0.55F) * (float) Mth.clamp((cone - off) / (cone * 0.4), 0.0, 1.0)
                    * SkyMath.rangeFade(l.reach(), horizon, fade);
            if (a <= 0.01F) continue;
            float[] c = SkyMath.colour(l.kind(), l.tint());
            int rgb = ((int) (Math.min(1, c[0] * 0.5F + 0.5F) * 255) << 16) | ((int) (Math.min(1, c[1] * 0.5F + 0.5F) * 255) << 8) | (int) (Math.min(1, c[2] * 0.5F + 0.5F) * 255);
            // Under the star, clear of its glow (a larger star sits its name a little lower).
            double radius = 0.6 * SkyMath.grow(l.count(), growth, growMax);
            float height = (float) (Math.tan(cone) * SkyDraw.DIST * 0.045);
            SkyDraw.name(e.getModelViewMatrix(), e.getCamera(), buffers, l.dir().x(), l.dir().y(), l.dir().z(), radius * 1.15 + Math.toDegrees(cone) * 0.03,
                    name(l), height, rgb, a);
        }
        buffers.endBatch();
    }

    /**
     * What a light is called through a First-sight glass: its name (a player's, else its seeded one). Visited too: its
     * name and what it is (its kind, its state, how many it stands for).
     */
    private static Component name(SkyMath.Light l) {
        var known = SkySync.clientKnown;
        boolean visited = known.visited().contains(l.id());
        String own = known.names().get(l.id());
        Component called = Component.literal(own != null ? own : io.github.rowena151.endoverhaul.sky.SkyNames.generate(SkySync.clientGraph.nameSeed(), l.id()));
        return visited ? Component.translatable("sky.endoverhaul.named", called, describe(l)) : called;
    }

    /** What a light is: its kind, its state, how many it stands for. */
    private static Component describe(SkyMath.Light l) {
        Component name = Component.translatable(SkyMath.nameKey(l.kind()));
        if (l.tint() != SkyGraph.Tint.NONE) name = Component.translatable("sky.endoverhaul.tinted", name,
                Component.translatable("sky.endoverhaul.tint." + l.tint().name().toLowerCase(java.util.Locale.ROOT)));
        if (l.count() > 1) name = Component.translatable("sky.endoverhaul.many", name, l.count());
        return name;
    }

    /**
     * Held on a light through a First-sight spyglass for a moment, the light's name and distance show on the action bar,
     * and the scan goes to the server (which names the light after a Name Tag in the other hand). A plain glass reads
     * nothing.
     */
    private static void spyglass() {
        Minecraft mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        // First-sight is only ever read through a raised glass.
        boolean sight = mc.player != null && io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.firstSight(mc.player);
        if (mc.player == null || mc.level == null || !sight || !skyShown(mc, camera)
                || SkyMath.brightness(mc.level.getStarBrightness(1.0F), mc.level.getRainLevel(1.0F)) <= 0.01F
                || !mc.level.canSeeSky(net.minecraft.core.BlockPos.containing(mc.player.getEyePosition()))) {
            spyTicks = 0;
            spied = null;
            scopedTicks = 0;
            return;
        }
        scopedTicks++;
        var look = mc.player.getViewVector(1.0F);
        SkyMath.Dir view = new SkyMath.Dir(look.x, look.y, look.z);
        double threshold = Math.toRadians(EndOverhaulConfig.skySpyglassDegrees());
        var cam = camera.getPosition();
        List<SkyMath.Light> lights = seen(lights(cam.x, cam.z), cam.x, cam.z);
        // Keep the light already held while the view stays on it, even if the lights were just recomputed.
        if (spied != null) {
            SkyMath.Light again = null;
            for (SkyMath.Light l : lights) if (l.seed() == spied.seed() && view.angleTo(l.dir()) < threshold) again = l;
            if (again == null && view.angleTo(spied.dir()) >= threshold) {
                spied = null;
                spyTicks = 0;
            } else if (again != null) spied = again;
        }
        if (spied == null) {
            double best = threshold;
            for (SkyMath.Light l : lights) {
                double a = view.angleTo(l.dir());
                if (a < best) {
                    best = a;
                    spied = l;
                }
            }
            spyTicks = 0;
            return;
        }
        int hold = Math.min(lens().amethyst ? EndOverhaulConfig.skyAmethystSpyglassTicks() : EndOverhaulConfig.skySpyglassTicks(),
                EndOverhaulConfig.firstSightScanTicks());
        if (++spyTicks == hold) {
            // Read: scanned (and with a named Name Tag in the other hand, the server renames it).
            long id = spied.id();
            if (!SkySync.clientKnown.scanned().contains(id)) SkySync.clientKnown = SkySync.clientKnown.withScanned(id);
            var conn = mc.getConnection();
            // The server locks the star as a travel target and answers "Aimed at" with its name and distance. With
            // Spyglass Improvements' hotkey no item is raised, so the scan says so (the server then reads a worn glass).
            if (conn != null && conn.hasChannel(io.github.rowena151.endoverhaul.sky.SkyLore.Scan.TYPE)) {
                boolean hotkey = mc.player.isScoping() && !mc.player.isUsingItem();
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new io.github.rowena151.endoverhaul.sky.SkyLore.Scan(id, hotkey));
                return;
            }
            // Its name and its distance, in End blocks from where the viewer stands in the End's frame.
            double sc = SkySync.clientGraph.viewerScale();
            long dist = Math.round(Math.hypot(spied.x() - cam.x * sc, spied.z() - cam.z * sc));
            mc.gui.setOverlayMessage(Component.translatable("sky.endoverhaul.distance", name(spied), dist), false);
        }
    }
}
