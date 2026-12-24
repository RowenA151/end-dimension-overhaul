package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

/**
 * The fog veil over the deep layer (plan "Deep layer": "below, obscured by fog so it doesn't ruin the theme of a biome
 * above it"): a bank of navy fog between {@code deepLayer.veilBottom} and {@code veilTop}, worked out per pixel from the
 * frame's depth ({@code shaders/core/deep_veil}), so it thickens smoothly down whatever stands in it. It is keyed only to
 * the camera's height (it reads no world data). From above it hides the slabs, all but a faint hint; from inside the layer
 * it is thinner, so the islands' undersides show dim overhead. Below the veil the fog closes to
 * {@code deepFogEnd} and turns deep blue, lifting to teal near the sea ({@code deepFogColor}, {@code deepFogColorSea}),
 * so the next slabs show.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DeepVeil {
    private DeepVeil() {}

    @Nullable
    private static ShaderInstance veil;
    @Nullable
    private static RenderTarget depth;

    /** The veil's own navy (it hides the layer from above, so it stays dark whatever the fog below). */
    private static final float NR = 0x0E / 255F, NG = 0x2A / 255F, NB = 0x3A / 255F;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        veil = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("deep_veil"), DefaultVertexFormat.POSITION), s -> veil = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The deep veil's shader did not load: the deep layer shows from above", ex);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            // the copy is the frame's size and only needed in a world: free it on the way out
            RenderTarget d = depth;
            depth = null;
            if (d != null) RenderSystem.recordRenderCall(d::destroyBuffers);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> dust());
        NeoForge.EVENT_BUS.addListener(DeepVeil::render);
        PackPass.replay(DeepVeil::render);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !below(e.getCamera())) return;
            float deep = depth(e.getCamera()), far = Math.min(e.getFarPlaneDistance(), UnderConfig.deepFogEnd());
            e.setNearPlaneDistance(Mth.lerp(deep, e.getNearPlaneDistance(), Math.min(e.getNearPlaneDistance(), far * (float) UnderConfig.deepFogStart())));
            e.setFarPlaneDistance(Mth.lerp(deep, e.getFarPlaneDistance(), far));
            e.setCanceled(true);
        });
        // In the Hanging Waters: vanilla lights any water's fog up to full brightness as the eyes get used to it, and shows too little
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (!underwater(e.getCamera()) || blind(e.getCamera())) return;
            int c = HangingWatersConfig.waterFogColor();
            e.setRed((c >> 16 & 255) / 255F);
            e.setGreen((c >> 8 & 255) / 255F);
            e.setBlue((c & 255) / 255F);
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, ViewportEvent.RenderFog.class, e -> {
            if (e.isCanceled() || !underwater(e.getCamera()) || blind(e.getCamera())) return;
            e.setNearPlaneDistance(-6);
            e.setFarPlaneDistance(HangingWatersConfig.waterFogEnd());
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (!below(e.getCamera())) return;
            // deep blue under the veil, lifting to the sea's teal near the tears: moody, but the shapes read against it
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL, top = UnderConfig.veilBottom();
            float t = (float) Mth.clamp((top - e.getCamera().getPosition().y) / Math.max(1, top - sea), 0, 1);
            int a = UnderConfig.deepFogColor(), b = UnderConfig.deepFogColorSea();
            float deep = depth(e.getCamera()), bone = Mth.lerp((float) e.getPartialTick(), dustBefore, dust);
            int c = BoneShoalsConfig.fogColor();
            e.setRed(Mth.lerp(deep, e.getRed(), Mth.lerp(bone, Mth.lerp(t, (a >> 16 & 255) / 255F, (b >> 16 & 255) / 255F), (c >> 16 & 255) / 255F)));
            e.setGreen(Mth.lerp(deep, e.getGreen(), Mth.lerp(bone, Mth.lerp(t, (a >> 8 & 255) / 255F, (b >> 8 & 255) / 255F), (c >> 8 & 255) / 255F)));
            e.setBlue(Mth.lerp(deep, e.getBlue(), Mth.lerp(bone, Mth.lerp(t, (a & 255) / 255F, (b & 255) / 255F), (c & 255) / 255F)));
        });
    }

    /** How deep in the Bone Shoals' pale dust the camera is, 0 to 1, now and a tick ago: it thickens and thins over a second or two. */
    private static float dust, dustBefore;

    private static void dust() {
        Minecraft mc = Minecraft.getInstance();
        dustBefore = dust;
        if (mc.level == null || mc.isPaused()) return;
        var camera = mc.gameRenderer.getMainCamera();
        boolean in = below(camera) && mc.level.getBiome(camera.getBlockPosition()).is(io.github.rowena151.endoverhaul.under.UnderBiomes.BONE_KEY);
        dust = Mth.clamp(dust + (in ? 0.03F : -0.03F), 0, 1);
    }

    /** Blindness and Darkness bring their own fog. */
    static boolean blind(net.minecraft.client.Camera camera) {
        return camera.getEntity() instanceof net.minecraft.world.entity.LivingEntity p
                && (p.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) || p.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS));
    }

    /** The camera in water under the veil. */
    static boolean underwater(net.minecraft.client.Camera camera) {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.END && camera.getPosition().y < UnderConfig.veilBottom() && UnderConfig.deepOn()
                && camera.getFluidInCamera() == net.minecraft.world.level.material.FogType.WATER;
    }

    /** The camera in the End's open air under the veil. */
    private static boolean below(net.minecraft.client.Camera camera) {
        var level = Minecraft.getInstance().level;
        // the height first: the fluid is the costly one, and the lightmap asks 256 times a tick
        return level != null && level.dimension() == Level.END && camera.getPosition().y < UnderConfig.veilBottom() && UnderConfig.deepOn()
                && camera.getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE;
    }

    /**
     * How far into the deep layer's own look the camera is: 0 over the veil's lower face, 1 from {@code deepBlend} blocks
     * under it. The fog, the sky ({@link AbyssSky}), the water's sheen ({@link WaterSheen}) and the light all ease in by it together.
     */
    static float depth(net.minecraft.client.Camera camera) {
        if (!below(camera)) return 0;
        return Mth.clamp((float) ((UnderConfig.veilBottom() - camera.getPosition().y) / UnderConfig.deepBlend()), 0, 1);
    }

    /**
     * How much of what hangs far over the islands (a domain's storm clouds) an eye at {@code y} still sees: all of it from above the
     * veil, {@code deepCloudShow} of it from the deep layer, in air or water. The clouds have no fog of their own, and shone
     * through the deep's as a bright ceiling.
     */
    static float cloudsLeft(double y) {
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.END || !UnderConfig.deepOn() || y >= UnderConfig.veilBottom()) return 1;
        // gone in the first third of the way in: the highest shoals' tops lie within deepBlend of the veil
        float deep = Mth.clamp((float) (3 * (UnderConfig.veilBottom() - y) / UnderConfig.deepBlend()), 0, 1);
        return Mth.lerp(deep, 1, (float) UnderConfig.deepCloudShow());
    }

    /**
     * The sea's glow on the rock: lifts the darkest light toward {@code deepLightColor} while the camera is in the deep
     * layer, and leaves lit places alone, so lamps and moss still stand out.
     */
    static void light(org.joml.Vector3f colors) {
        float k = (float) UnderConfig.deepLight() * depth(Minecraft.getInstance().gameRenderer.getMainCamera());
        if (k <= 0) return;
        int c = UnderConfig.deepLightColor();
        colors.x += (1 - Mth.clamp(colors.x, 0, 1)) * k * (c >> 16 & 255) / 255F;
        colors.y += (1 - Mth.clamp(colors.y, 0, 1)) * k * (c >> 8 & 255) / 255F;
        colors.z += (1 - Mth.clamp(colors.z, 0, 1)) * k * (c & 255) / 255F;
    }

    private static void render(RenderLevelStageEvent e) {
        ShaderInstance shader = veil;
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || shader == null || !UnderConfig.veil() || !UnderConfig.deepOn()) return;
        // a pack's own pipeline would lose this shader: only the replay after it draws the veil
        if (DeckMesh.shaderPackInUse() && !PackPass.replaying()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.END) return;
        double y = e.getCamera().getPosition().y;
        int lo = UnderConfig.veilBottom(), hi = Math.max(lo + 1, UnderConfig.veilTop());
        // thinner from inside the layer; it eases between the two while the camera passes through the bank
        double up = Mth.clamp((y - lo) / (hi - lo), 0, 1);
        double total = Math.min(0.999, UnderConfig.veilOpacity() * Mth.lerp(up, UnderConfig.veilFromBelow(), 1.0));
        if (total <= 0.001) return;

        FogReach planes = FogReach.now();
        float fogStart = planes.start(), fogEnd = planes.end();
        float reach = Math.min(fogEnd, mc.options.getEffectiveRenderDistance() * 16F);
        // Distant Horizons' land goes on past the loaded chunks: the bank covers it out there too, in the air's own colour
        float farReach = reach;
        if (FarLand.wanted() && RenderSystem.getShaderFogEnd() > mc.options.getEffectiveRenderDistance() * 64F) {
            farReach = Math.max(reach, FarLand.reach());
        }
        if (y - hi > farReach || lo - y > farReach) return;

        // The world's depth, copied: the frame's own can't be read while it is drawn on. Fabulous graphics draws this stage
        // on the translucent layer's target, whose depth has the glass and water too.
        RenderTarget from = mc.getMainRenderTarget(), layer = e.getLevelRenderer().getTranslucentTarget();
        if (layer != null && Minecraft.useShaderTransparency() && !PackPass.replaying()) from = layer;
        int drawingOn = GlStateManager.getBoundFramebuffer();
        if (depth == null) depth = new TextureTarget(from.width, from.height, true, Minecraft.ON_OSX);
        else if (depth.width != from.width || depth.height != from.height) depth.resize(from.width, from.height, Minecraft.ON_OSX);
        if (from.isStencilEnabled() && !depth.isStencilEnabled()) depth.enableStencil(); // a blit of depth needs matching formats
        depth.copyDepthFrom(from);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, drawingOn);
        GlStateManager._viewport(0, 0, from.width, from.height);

        float[] fog = RenderSystem.getShaderFogColor();
        shader.setSampler("DepthSampler", depth.getDepthTextureId());
        shader.safeGetUniform("InverseMat").set(new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).invert());
        shader.safeGetUniform("Slab").set((float) (lo - y), (float) (hi - y));
        shader.safeGetUniform("Density").set((float) (-Math.log(1 - total) / (hi - lo)));
        shader.safeGetUniform("Samples").set(UnderConfig.veilSamples());
        shader.safeGetUniform("VeilColor").set(NR, NG, NB);
        shader.safeGetUniform("AirColor").set(fog[0], fog[1], fog[2]);
        shader.safeGetUniform("AirFog").set(fogStart, fogEnd, reach);
        shader.safeGetUniform("FarReach").set(farReach);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        // the alpha too: on Fabulous's translucent layer a pixel left at 0 is dropped, and with it the veil over plain rock
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShader(() -> shader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(0, 0, 0);
        b.addVertex(1, 0, 0);
        b.addVertex(1, 1, 0);
        b.addVertex(0, 1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
