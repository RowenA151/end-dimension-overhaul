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
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Whether a fog of ours closes the view in (the deep layer's gloom, the Starveil's band, a storm bank, a grove's or fen's haze),
 * for the mods that throw the game's fog away: Distant Horizons ({@link FarLand}) and shader packs. A pack has its own idea
 * of the End's air and sky, and lit the deep void behind the rock with its purple sky; so after a pack the fog is laid over
 * its finished frame, worked out per pixel from the depth, as far as it hides the sky too. A mere haze (a grove's, a fen's,
 * the duskcaps' mist) is left to the pack's own air, and what is drawn after the pack meets that ({@link #met}).
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CloseFog {
    private CloseFog() {}

    /** Our fog counts in full from this share of the plain fog's end down. */
    private static final float FULL = 0.7F;
    /** The terrain fog's end before ours changed it, and as a share of it, after. */
    private static float plain, plainStart, share = 1;
    /** How thick our fogs stand all round the camera, 0 to 1: at a short render distance theirs is the plain fog's end, and only this tells. */
    private static float around;

    @Nullable
    private static ShaderInstance shader;
    /** The pack's frame, copied: it can't be read while it is drawn on. */
    @Nullable
    private static RenderTarget copy;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        shader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("close_fog"), DefaultVertexFormat.POSITION), s -> shader = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The close fog's shader did not load: under a shader pack the deep layer has the pack's air", ex);
        }
    }

    public static void register() {
        // before any of our fogs, and after all of them (cancelled events too: that is how ours take effect)
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() == FogRenderer.FogMode.FOG_TERRAIN) plain = e.getFarPlaneDistance();
            EndLight.haze(e);
            if (e.getMode() == FogRenderer.FogMode.FOG_TERRAIN) plainStart = e.getNearPlaneDistance();
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
            var level = Minecraft.getInstance().level;
            boolean air = level != null && level.dimension() == Level.END && e.getCamera().getFluidInCamera() == FogType.NONE;
            share = air && plain > 0 ? Math.min(1, e.getFarPlaneDistance() / plain) : 1;
            // the Hanging Waters' own fog closes in just so: a pack's water is its sky's colour, not the End's teal
            deep = air ? DeepVeil.depth(e.getCamera()) : DeepVeil.underwater(e.getCamera()) && !DeepVeil.blind(e.getCamera()) ? 1 : 0;
            around = !air ? deep : TearsView.under(e.getCamera()) ? 1 : Math.max(deep, Math.max(StormFog.drawn(), Starveil.band(e.getCamera())));
            EndLight.keepHaze(e);
            FarLand.fog(e);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            share = 1;
            around = deep = 0;
            RenderTarget c = copy;
            copy = null;
            if (c != null) RenderSystem.recordRenderCall(c::destroyBuffers);
        });
        PackPass.replay(CloseFog::render); // first of all: the sheets and seas after it bring their own fog
    }

    /** The plain fog's end this frame. */
    static float plain() {
        return plain;
    }

    /** Where this frame's terrain fog has hidden everything, ours or the plain one, in blocks; far past all we draw if there is none. */
    static float end() {
        float[] far = FarLand.closeFog();
        return far != null ? far[1] : FarLand.airy() || plain <= 0 ? Float.MAX_VALUE : PackPass.ranLast() ? Mth.lerp(around, plain, plain * share) : plain * share;
    }

    /**
     * The planes that show after a pack, of this frame's {@code start} and {@code end}: ours as far as they are laid over its
     * frame, else the plain ones. What is drawn after it goes by these, or it would end at a haze that isn't there.
     */
    static float[] met(float start, float end) {
        if (!closing() || plain <= 0) return new float[] {start, end};
        return new float[] {Mth.lerp(around, plainStart, start), Mth.lerp(around, plain, end)};
    }

    /** Whether one of our fogs closes in at all. */
    static boolean closing() {
        return share < 0.999F || around > 0;
    }

    /** How far: 0 for not at all, 1 where our fog has its own planes in full. */
    static float amount() {
        float t = Mth.clamp((1 - share) / (1 - FULL), 0, 1);
        return Math.max(around, t * t * (3 - 2 * t));
    }

    /** How much of the sky it hides: all of it where our fog is thick all round, none in a mere haze. */
    static float allRound() {
        return around;
    }

    /** How far the eye is into the deep layer, or 1 in its water. */
    private static float deep;

    static float deep() {
        return deep;
    }

    /**
     * How much night vision a shader pack is told of in the deep layer and, less, over the Starveil, coming on as the eye
     * climbs out of that (not in a storm, which is to darken it), so that land it leaves unlit there is dim and not black.
     */
    public static float packLight() {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return 0;
        float sky = Starveil.over(mc.gameRenderer.getMainCamera().getPosition().y) * (1 - Mth.clamp(StormFog.drawn(), 0, 1));
        return Math.max(deep * (float) EndOverhaulConfig.packDeepLight(), sky * (float) EndOverhaulConfig.packSkyLight());
    }

    private static void render(RenderLevelStageEvent e) {
        ShaderInstance s = shader;
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !PackPass.afterPack() || s == null || !closing()) return;
        // As much over the land as over the sky: a haze that leaves the sky to the pack (a grove's,
        // a fen's) stood every far tree as a flat teal shape before the pack's purple sky (Rowen's laptop, 2026-12-23).
        float amount = allRound();
        if (amount <= 0.002F) return;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null || copy.isStencilEnabled() != main.isStencilEnabled()) {
            if (copy != null) copy.destroyBuffers();
            copy = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) copy.enableStencil(); // a blit of depth needs matching formats
        } else if (copy.width != main.width || copy.height != main.height) copy.resize(main.width, main.height, Minecraft.ON_OSX);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        main.bindWrite(true);

        FogReach planes = PackPass.ours();
        float[] fog = RenderSystem.getShaderFogColor();
        s.setSampler("DiffuseSampler", copy.getColorTextureId());
        s.setSampler("DepthSampler", copy.getDepthTextureId());
        s.safeGetUniform("InverseMat").set(new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).invert());
        s.safeGetUniform("AirColor").set(fog[0], fog[1], fog[2]);
        s.safeGetUniform("AirFog").set(planes.start(), planes.end());
        s.safeGetUniform("Amount").set(amount);
        s.safeGetUniform("Water").set(e.getCamera().getFluidInCamera() == FogType.WATER ? (float) EndOverhaulConfig.packWaterTint() : -1F);
        s.safeGetUniform("Hush").set(PackGlow.bliss() ? deep * (float) EndOverhaulConfig.packDeepHush() : 0);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO,
                GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(() -> s);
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
