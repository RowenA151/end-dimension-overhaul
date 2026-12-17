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
 * its size, brightness and colour the only things that differ. A spyglass held on a light for a moment names it.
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
    private static List<SkyMath.Light> lights(double camX, double camZ) {
        SkySync.Graph g = SkySync.clientGraph;
        // Through an Amethyst Spyglass: further (distant stars lift off the horizon), one kind.
        Lens lens = lens();
        double ex = camX * g.viewerScale(), ez = camZ * g.viewerScale();
        if (g == cachedGraph && lens.equals(cachedLens) && Math.hypot(ex - cachedX, ez - cachedZ) < g.halfway() / 100.0) return cached;
        // The glass keeps every naked-eye star as it is and only adds stars past the naked-eye horizon, and hides other
        // kinds: no star ever moves when a spyglass is held or raised (the stars are the same either way, only more of them).
        List<SkyGraph.Node> stars = g.stars().stars();
        List<SkyGraph.Node> nodes = lens.kind == null ? stars : stars.stream().filter(n -> n.kind() == lens.kind).toList();
        cached = lens.amethyst
                ? SkyMath.lights(nodes, ex, ez, g.halfway(), g.latticeHalfway(), g.horizon(), 0, g.horizon() * EndOverhaulConfig.skyAmethystRange(), 0)
                : SkyMath.lights(nodes, ex, ez, g.halfway(), g.latticeHalfway(), g.horizon(), 0);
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
    private static List<SkyMath.Light> seen(List<SkyMath.Light> lights, double camX, double camZ) {
        double s = SkySync.clientGraph.viewerScale(), ex = camX * s, ez = camZ * s;
        List<SkyMath.Light> out = new java.util.ArrayList<>(lights.size());
        for (SkyMath.Light l : lights) out.add(l.seenFrom(ex, ez));
        return out;
    }

    /** How the sky is being looked at: plainly, or through an Amethyst Spyglass set to a kind (null: all). */
    private record Lens(boolean amethyst, @javax.annotation.Nullable SkyGraph.Kind kind) {}

    private static final Lens PLAIN = new Lens(false, null);
    private static Lens cachedLens = PLAIN;

    /**
     * Held, not only raised: the lights sit where the glass reads them, so a light aimed at by eye is still there when the
     * glass goes up.
     */
    private static Lens lens() {
        var p = Minecraft.getInstance().player;
        if (p == null) return PLAIN;
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            var stack = p.getItemInHand(hand);
            if (stack.getItem() instanceof io.github.rowena151.endoverhaul.item.AmethystSpyglassItem)
                return new Lens(true, io.github.rowena151.endoverhaul.item.AmethystSpyglassItem.filter(stack));
        }
        return PLAIN;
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
        boolean sight = mc.player != null && io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.starsight(mc.player);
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
                float a = bright * c[3] * Math.min(SkyMath.nearness(l.reach(), near), SkyMath.nearness(t.reach(), near)) * lines * (held ? 1.8F : 1.0F);
                SkyDraw.line(b, pose, l.dir().x(), l.dir().y(), l.dir().z(), t.dir().x(), t.dir().y(), t.dir().z(), lineWidth * (held ? 1.4F : 1.0F), c, a);
            }
        for (SkyMath.Light l : lights) {
            float[] c = SkyMath.colour(l.kind(), l.tint());
            float grow = SkyMath.grow(l.count(), growth, growMax);
            // One gate is a quiet star; a knot of them is larger and brighter (alpha tops out at full).
            float a = bright * c[3] * SkyMath.nearness(l.reach(), near) * Math.min(1.0F, 0.9F * grow);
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
        if (scoped || sight) names(e, lights, bright, zoom, growth, growMax, scoped, sight);
    }

    private static final float[] WHITE = {1.0F, 0.97F, 0.92F};

    /** Through a spyglass, the stars in view are named under them, fading in; the one held on most. */
    private static void names(RenderLevelStageEvent e, List<SkyMath.Light> lights, float bright, float zoom, double growth, int growMax, boolean scoped, boolean sight) {
        Minecraft mc = Minecraft.getInstance();
        var look = mc.player.getViewVector(1.0F);
        SkyMath.Dir view = new SkyMath.Dir(look.x, look.y, look.z);
        // Starsight by eye names only the lights near the look, so the sky is not covered in words.
        double cone = scoped ? Math.atan(zoom * Math.tan(Math.toRadians(35))) : Math.toRadians(EndOverhaulConfig.starsightConeDegrees());
        float in = Mth.clamp(scopedTicks / 12.0F, 0.0F, 1.0F);
        var buffers = mc.renderBuffers().bufferSource();
        for (SkyMath.Light l : lights) {
            double off = view.angleTo(l.dir());
            if (off > cone) continue;
            boolean held = spied != null && spied.seed() == l.seed();
            float a = bright * in * (held ? 0.95F : 0.55F) * (float) Mth.clamp((cone - off) / (cone * 0.4), 0.0, 1.0);
            float[] c = SkyMath.colour(l.kind(), l.tint());
            int rgb = ((int) (Math.min(1, c[0] * 0.5F + 0.5F) * 255) << 16) | ((int) (Math.min(1, c[1] * 0.5F + 0.5F) * 255) << 8) | (int) (Math.min(1, c[2] * 0.5F + 0.5F) * 255);
            // Under the star, clear of its glow (a larger star sits its name a little lower).
            double radius = 0.6 * SkyMath.grow(l.count(), growth, growMax);
            float height = (float) (Math.tan(cone) * SkyDraw.DIST * 0.045);
            SkyDraw.name(e.getModelViewMatrix(), e.getCamera(), buffers, l.dir().x(), l.dir().y(), l.dir().z(), radius * 1.15 + Math.toDegrees(cone) * 0.03,
                    name(l, sight), height, rgb, a);
        }
        buffers.endBatch();
    }

    /**
     * What a light is called. Not yet scanned: "Unknown light". Scanned: its name (a player's, else its seeded one).
     * Visited too: its name and what it is (its kind, its state, how many it stands for).
     */
    private static Component name(SkyMath.Light l, boolean sight) {
        var known = SkySync.clientKnown;
        boolean visited = known.visited().contains(l.id());
        // Starsight (T18) reads a light's name without a scan.
        if (!sight && !visited && !known.scanned().contains(l.id())) return Component.translatable("sky.endoverhaul.unknown");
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

    /** Held on a light through a spyglass for a moment, the light is named on the action bar. */
    private static void spyglass() {
        Minecraft mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        boolean sight = mc.player != null && io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.starsight(mc.player);
        boolean scoping = mc.player != null && mc.player.isScoping();
        if (mc.player == null || mc.level == null || !(scoping || sight) || !skyShown(mc, camera)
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
        double threshold = Math.toRadians(scoping ? EndOverhaulConfig.skySpyglassDegrees() : EndOverhaulConfig.starsightDegrees());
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
        int hold = !scoping ? EndOverhaulConfig.starsightTicks()
                : lens().amethyst ? EndOverhaulConfig.skyAmethystSpyglassTicks() : EndOverhaulConfig.skySpyglassTicks();
        if (sight) hold = Math.min(hold, EndOverhaulConfig.starsightTicks());
        if (++spyTicks == hold) {
            // Read: its name is known from now on (and with a named Name Tag in the other hand, the server renames it).
            long id = spied.id();
            // Only a raised spyglass scans (and renames, with a Name Tag): a Starsight glance only reads.
            if (scoping && !SkySync.clientKnown.scanned().contains(id)) SkySync.clientKnown = SkySync.clientKnown.withScanned(id);
            var conn = mc.getConnection();
            if (scoping && conn != null && conn.hasChannel(io.github.rowena151.endoverhaul.sky.SkyLore.Scan.TYPE))
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new io.github.rowena151.endoverhaul.sky.SkyLore.Scan(id));
            if (sight) {
                // Starsight: the distance too, in End blocks from where the viewer stands in the End's frame.
                double sc = SkySync.clientGraph.viewerScale();
                long dist = Math.round(Math.hypot(spied.x() - cam.x * sc, spied.z() - cam.z * sc));
                mc.gui.setOverlayMessage(Component.translatable("sky.endoverhaul.distance", name(spied, true), dist), false);
            } else mc.gui.setOverlayMessage(name(spied, false), false);
        }
    }
}
