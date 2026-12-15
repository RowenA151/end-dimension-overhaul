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
import org.joml.Vector3f;

/**
 * The network in the Overworld night sky (docs/06): drawn just after vanilla's sky, fading with daylight and rain like
 * the stars, from the camera's own position × the Overworld-to-End scale. Lights by kind and state come from the pure
 * {@link SkyMath}; this class only draws them. A spyglass held on a light for a moment names it.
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
        });
    }

    /**
     * The lights as seen from the camera at Overworld (x, z); recomputed when the graph changes or the viewer has
     * moved far enough (a hundredth of the halfway distance, in End blocks) for a light to shift visibly.
     */
    private static List<SkyMath.Light> lights(double camX, double camZ) {
        SkySync.Graph g = SkySync.clientGraph;
        // Through an Amethyst Spyglass: further (distant links lift off the horizon), sharper (fewer merged), one kind.
        Lens lens = lens();
        double ex = camX * g.viewerScale(), ez = camZ * g.viewerScale();
        if (g == cachedGraph && lens.equals(cachedLens) && Math.hypot(ex - cachedX, ez - cachedZ) < g.halfway() / 100.0) return cached;
        double range = lens.amethyst ? EndOverhaulConfig.skyAmethystRange() : 1.0;
        double merge = Math.toRadians(g.mergeDegrees()) * (lens.amethyst ? EndOverhaulConfig.skyAmethystMerge() : 1.0);
        List<SkyGraph.Node> nodes = lens.kind == null ? g.nodes() : g.nodes().stream().filter(n -> n.kind() == lens.kind).toList();
        cached = SkyMath.lights(nodes, ex, ez, g.halfway() * range, g.latticeHalfway() * range, g.horizon(), merge);
        cachedGraph = g;
        cachedLens = lens;
        cachedX = ex;
        cachedZ = ez;
        return cached;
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

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (SkySync.clientGraph.nodes().isEmpty() || !skyShown(mc, e.getCamera())) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float bright = SkyMath.brightness(mc.level.getStarBrightness(partial), mc.level.getRainLevel(partial));
        if (bright <= 0.01F) return;
        var cam = e.getCamera().getPosition();
        List<SkyMath.Light> lights = lights(cam.x, cam.z);
        if (lights.isEmpty()) return;
        float scale = (float) EndOverhaulConfig.skyLightScale();
        // Through a spyglass (and further still with a zoom mod) a light would swell to a block filling the glass: keep
        // it a point, shrinking with the zoom (a third at vanilla's zoom, less still zoomed further).
        if (mc.player != null && mc.player.isScoping()) scale *= Mth.clamp(mc.player.getFieldOfViewModifier() * 3.3F, 0.1F, 1.0F);
        double time = mc.level.getGameTime() + partial;
        Matrix4f pose = e.getModelViewMatrix();
        RenderSystem.enableBlend();
        // Additive colour, but leave the framebuffer's alpha alone (shader packs and screenshots read it).
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (SkyMath.Light l : lights) {
            float[] c = SkyMath.colour(l.kind(), l.tint());
            float a = bright * c[3];
            if (l.flicker()) {
                // Each loose light stutters on its own phase, seeded from where it is.
                double p = (l.seed() & 0xffff) / 65536.0 * Math.PI * 2;
                a *= 0.35F + 0.65F * (float) Math.abs(Math.sin(time * 0.31 + p) * Math.sin(time * 0.07 + p * 3));
            }
            float size = SkyMath.size(l.kind(), l.count(), scale);
            // A soft halo under a bright core, so a light reads as more than a star.
            quad(b, pose, l.dir(), size * 2.2F, c, a * 0.25F);
            quad(b, pose, l.dir(), size, c, a);
        }
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder b, Matrix4f pose, SkyMath.Dir d, float size, float[] c, float a) {
        float dist = 100.0F;
        Vector3f n = new Vector3f((float) d.x(), (float) d.y(), (float) d.z());
        Vector3f centre = new Vector3f(n).mul(dist);
        Vector3f up = Math.abs(n.y) > 0.99F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f u = new Vector3f(up).cross(n).normalize().mul(size);
        Vector3f v = new Vector3f(n).cross(u).normalize().mul(size);
        float r = c[0], g = c[1], bl = c[2];
        b.addVertex(pose, centre.x - u.x - v.x, centre.y - u.y - v.y, centre.z - u.z - v.z).setColor(r, g, bl, a);
        b.addVertex(pose, centre.x - u.x + v.x, centre.y - u.y + v.y, centre.z - u.z + v.z).setColor(r, g, bl, a);
        b.addVertex(pose, centre.x + u.x + v.x, centre.y + u.y + v.y, centre.z + u.z + v.z).setColor(r, g, bl, a);
        b.addVertex(pose, centre.x + u.x - v.x, centre.y + u.y - v.y, centre.z + u.z - v.z).setColor(r, g, bl, a);
    }

    /** Held on a light through a spyglass for a moment, the light is named on the action bar. */
    private static void spyglass() {
        Minecraft mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        if (mc.player == null || mc.level == null || !mc.player.isScoping() || !skyShown(mc, camera)
                || SkyMath.brightness(mc.level.getStarBrightness(1.0F), mc.level.getRainLevel(1.0F)) <= 0.01F
                || !mc.level.canSeeSky(net.minecraft.core.BlockPos.containing(mc.player.getEyePosition()))) {
            spyTicks = 0;
            spied = null;
            return;
        }
        var look = mc.player.getViewVector(1.0F);
        SkyMath.Dir view = new SkyMath.Dir(look.x, look.y, look.z);
        double threshold = Math.toRadians(EndOverhaulConfig.skySpyglassDegrees());
        var cam = camera.getPosition();
        List<SkyMath.Light> lights = lights(cam.x, cam.z);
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
        int hold = lens().amethyst ? EndOverhaulConfig.skyAmethystSpyglassTicks() : EndOverhaulConfig.skySpyglassTicks();
        if (++spyTicks == hold) {
            SkyMath.Light l = spied;
            String key = "sky.endoverhaul." + l.kind().name().toLowerCase(java.util.Locale.ROOT);
            Component name = Component.translatable(key);
            if (l.tint() != SkyGraph.Tint.NONE) name = Component.translatable("sky.endoverhaul.tinted", name,
                    Component.translatable("sky.endoverhaul.tint." + l.tint().name().toLowerCase(java.util.Locale.ROOT)));
            if (l.count() > 1) name = Component.translatable("sky.endoverhaul.many", name, l.count());
            mc.gui.setOverlayMessage(name, false);
        }
    }
}
