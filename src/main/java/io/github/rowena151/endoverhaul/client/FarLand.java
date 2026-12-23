package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.dh.DistantHorizonsBridge;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.LookConfig;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The far land Distant Horizons draws past the loaded chunks, made part of the world our see-through effects see. It is
 * drawn with a depth of its own that never reaches the game's: to the void sea, the storms, the veils and First-sight a far
 * island was empty sky, and the sea was laid straight over every island standing in front of it.
 * <ul>
 *   <li>{@link #merge}: before the effects are drawn ({@link PackPass}), the far land's depth is written into the game's,
 *       wherever no loaded chunk was drawn. Land past the game's far plane goes just inside it: behind everything we draw.</li>
 *   <li>{@link #beforeFog}: from under the Starveil the sky layer is not to be seen, so its far islands are taken out
 *       before they are laid over the frame, as {@code LevelRendererSkyCullMixin} does for the near ones.</li>
 *   <li>{@link #fog}: it takes all terrain fog away, and with it the deep layer's gloom, the Starveil's band, the storm banks'
 *       and the grove's haze. Where one of those closes in, the fog stays, over the far land too.</li>
 * </ul>
 * Without Distant Horizons nothing here runs. Its API is only touched in {@link DistantHorizonsBridge}.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FarLand {
    private FarLand() {}

    @Nullable
    private static ShaderInstance mergeShader, cutShader, airShader;
    /** The game's depth, copied: it can't be read while it is written. */
    @Nullable
    private static RenderTarget near;
    /** This frame's far land: how its depth turns back into places, and how far out it goes. */
    private static final Matrix4f toFarScreen = new Matrix4f();
    private static float reach;
    private static boolean drawn, present;
    /** Far land up to here is the Void Tears: the void sea's shade ({@link VoidSurface}) lies just under their far, coarser top. */
    private static final double TEARS = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL + 2;
    /** A copy of the far depth with its framebuffer, and a framebuffer onto the far land's own textures. */
    private static int cutTexture, cutBuffer, farBuffer, cutWidth, cutHeight;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        if (!ModList.get().isLoaded("distanthorizons")) return;
        mergeShader = cutShader = airShader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("far_land_merge"), DefaultVertexFormat.POSITION), s -> mergeShader = s);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("far_land_cut"), DefaultVertexFormat.POSITION), s -> cutShader = s);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("far_air"), DefaultVertexFormat.POSITION), s -> airShader = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The far land's shaders did not load: the void sea and the clouds draw over Distant Horizons' land", ex);
        }
    }

    public static void register() {
        if (!ModList.get().isLoaded("distanthorizons")) return;
        try {
            DistantHorizonsBridge.register();
            present = true;
        } catch (LinkageError | RuntimeException ex) {
            broken(ex);
            return;
        }
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> drawn = false);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> layers());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            drawn = false;
            close = false;
            RenderSystem.recordRenderCall(FarLand::release);
        });
    }

    /** Its API is not the one we know: from here on nothing of this runs. */
    public static void broken(Throwable ex) {
        present = drawn = close = false;
        try { // what of its settings we hold, given back if that much still works
            if (kept) DistantHorizonsBridge.keepFog(false);
            if (layered) DistantHorizonsBridge.moreLayers(false);
        } catch (LinkageError | RuntimeException again) {
            ex.addSuppressed(again);
        }
        kept = layered = false;
        EndOverhaul.LOGGER.warn("This Distant Horizons is not one we know: the void sea and the clouds draw over its land", ex);
    }

    /** Distant Horizons starts on this frame's far land. */
    public static void drawing(Matrix4f projection, Matrix4f modelView, float far) {
        toFarScreen.set(projection).mul(modelView);
        reach = far;
        drawn = present;
    }

    /** Whether Distant Horizons is there, and is one we know. */
    static boolean present() {
        return present;
    }

    /** Whether far land was drawn this frame. */
    static boolean drawn() {
        return drawn;
    }

    /** Whether anything of ours will be drawn over it: in the End, or with First-sight's grade on anywhere. */
    static boolean wanted() {
        var level = Minecraft.getInstance().level;
        return drawn && level != null && (level.dimension() == Level.END || FirstSightClient.active());
    }

    /** How far out the far land goes, in blocks. */
    static float reach() {
        return reach;
    }

    /** Whether a fog of ours closes in this frame, and to where; whether Distant Horizons was told so. */
    private static boolean close, kept;
    private static final float[] closePlanes = new float[2];

    /**
     * Where one of our fogs closes in ({@link CloseFog}, which calls this after them all), has Distant Horizons leave it
     * alone. Far land shows past the loaded chunks, so the fog can't start from their edge, as ours do: it comes in from
     * the far land's end instead, until it has its own planes in full.
     */
    static void fog(ViewportEvent.RenderFog e) {
        if (!present) return;
        // Blindness and Darkness close in nearer than ours, and Distant Horizons leaves those alone by itself
        close = CloseFog.closing() && !DeepVeil.blind(e.getCamera());
        if (close) {
            // by the same factor a step, so half way in the fog already hides most of the far land
            float by = (float) Math.pow(Math.max(1, reach / Math.max(1, CloseFog.plain())), 1 - CloseFog.amount());
            closePlanes[0] = e.getNearPlaneDistance() * by;
            closePlanes[1] = e.getFarPlaneDistance() * by;
            e.setNearPlaneDistance(closePlanes[0]);
            e.setFarPlaneDistance(closePlanes[1]);
            e.setCanceled(true);
        }
        if (!close && !kept) return; // while it is on, asked again every frame: Distant Horizons clears it itself in each frame it draws
        kept = close;
        try {
            DistantHorizonsBridge.keepFog(kept);
        } catch (LinkageError | RuntimeException ex) {
            broken(ex);
        }
    }

    /** Whether its Vertical Quality is raised now. */
    private static boolean layered;

    /** The End needs more layers a spot than Distant Horizons keeps by default: asks for them there, and gives them back on leaving. */
    private static void layers() {
        var level = Minecraft.getInstance().level;
        boolean want = present && level != null && level.dimension() == Level.END && LookConfig.FAR_LAYERS.i() == 1;
        if (!present || want == layered && (!want || level.getGameTime() % 100 != 0)) return; // it may forget: asked again now and then
        try {
            layered = DistantHorizonsBridge.moreLayers(want) && want;
        } catch (LinkageError | RuntimeException ex) {
            broken(ex);
        }
    }

    /** Whether the far land gets the End's own air this frame, and Distant Horizons' fog stays away. */
    public static boolean airy() {
        var level = Minecraft.getInstance().level;
        return drawn && airShader != null && LookConfig.FAR_AIR.get() > 0 && level != null && level.dimension() == Level.END && !DeckMesh.shaderPackInUse()
                && Minecraft.getInstance().gameRenderer.getMainCamera().getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE;
    }

    /** Where that air starts, and where all is sky. */
    static float airStart() {
        return Math.min(LookConfig.FAR_AIR_START.f(), airEnd() * 0.5F);
    }

    static float airEnd() {
        return Math.min(LookConfig.FAR_AIR_END.f(), reach * 0.95F);
    }

    /** Lays the air over near and far land, each by its true distance, before anything see-through is drawn on them. */
    private static void air(int far, Matrix4f projection, Matrix4f modelView) {
        ShaderInstance s = airShader;
        s.setSampler("FarSampler", far);
        s.setSampler("NearSampler", near.getDepthTextureId());
        s.safeGetUniform("FarToWorld").set(new Matrix4f(toFarScreen).invert());
        s.safeGetUniform("NearToWorld").set(new Matrix4f(projection).mul(modelView).invert());
        s.safeGetUniform("Air").set(airStart(), airEnd(), LookConfig.FAR_AIR_CURVE.f());
        s.safeGetUniform("Strength").set(LookConfig.FAR_AIR.f());
        // in the deep layer the sky has the fog's colour itself, and under Void Tears the fog is the water's: there the land keeps it
        float shut = close && closePlanes[1] > closePlanes[0] && !TearsView.under(Minecraft.getInstance().gameRenderer.getMainCamera()) ? 1 - CloseFog.deep() : 0;
        s.safeGetUniform("Shut").set(closePlanes[0], closePlanes[1], RenderSystem.getShaderFogShape() == FogShape.CYLINDER ? 1F : 0F, shut);
        AbyssSky.colours(s);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO,
                GlStateManager.DestFactor.ONE);
        quad(s);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** Gives {@code s} this frame's far land, as its depth and the way from that to places; false if there is none. */
    static boolean place(ShaderInstance s) {
        int far = depthTexture();
        if (far == 0) return false;
        s.setSampler("FarSampler", far);
        s.safeGetUniform("FarToWorld").set(new Matrix4f(toFarScreen).invert());
        return true;
    }

    /** The start and end of the fog of ours that closes in now; null: none does. */
    @Nullable
    public static float[] closeFog() {
        return close ? closePlanes : null;
    }

    private static int colourTexture() {
        try {
            return DistantHorizonsBridge.colorTexture();
        } catch (LinkageError | RuntimeException ex) {
            broken(ex);
            return 0;
        }
    }

    private static int depthTexture() {
        try {
            return DistantHorizonsBridge.depthTexture();
        } catch (LinkageError | RuntimeException ex) {
            broken(ex);
            return 0;
        }
    }

    /** Writes the far land's depth into the main target's where nothing nearer was drawn. The main target is bound after. */
    static void merge(Matrix4f projection, Matrix4f modelView) {
        ShaderInstance s = mergeShader;
        int far = wanted() && s != null ? depthTexture() : 0;
        if (far == 0) return;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (near == null || near.isStencilEnabled() != main.isStencilEnabled()) {
            if (near != null) near.destroyBuffers();
            near = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) near.enableStencil(); // a blit of depth needs matching formats
        } else if (near.width != main.width || near.height != main.height) near.resize(main.width, main.height, Minecraft.ON_OSX);
        near.copyDepthFrom(main);
        main.bindWrite(true);
        if (airy()) air(far, projection, modelView);
        s.setSampler("FarSampler", far);
        s.setSampler("NearSampler", near.getDepthTextureId());
        s.safeGetUniform("FarToNear").set(new Matrix4f(projection).mul(modelView).mul(new Matrix4f(toFarScreen).invert()));
        RenderSystem.colorMask(false, false, false, false);
        try {
            screen(s);
        } finally {
            RenderSystem.colorMask(true, true, true, true);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
    }

    /**
     * Distant Horizons has drawn the far land and is about to fog it and lay it over the frame: takes the sky layer out of it
     * for an eye under the veil, and the Void Tears, which stood out as a pale floor: the void sea's shade goes there. Not under a shader pack, which draws the far land itself, into buffers of its own.
     */
    public static void beforeFog() {
        Minecraft mc = Minecraft.getInstance();
        ShaderInstance s = cutShader;
        if (!drawn || s == null || mc.level == null || mc.level.dimension() != Level.END || DeckMesh.shaderPackInUse()) return;
        var camera = mc.gameRenderer.getMainCamera();
        double y = camera.getPosition().y;
        int from = Starveil.cullFrom(camera);
        int far = depthTexture(), colour = colourTexture();
        if (far == 0 || colour == 0) return;
        int target = GlStateManager.getBoundFramebuffer();
        RenderTarget main = mc.getMainRenderTarget();
        int w = main.width, h = main.height;
        if (cutTexture == 0 || cutWidth != w || cutHeight != h) build(w, h);

        // its depth, copied: it can't be read while it is written
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, farBuffer);
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, colour, 0);
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, far, 0);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, cutBuffer);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);

        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, farBuffer);
        GlStateManager._viewport(0, 0, w, h);
        s.setSampler("FarSampler", cutTexture);
        s.safeGetUniform("FarToWorld").set(new Matrix4f(toFarScreen).invert());
        s.safeGetUniform("Keep").set(y > TEARS && EndOverhaulConfig.voidSurface() ? (float) (TEARS - y) : -1e9F, from == Integer.MAX_VALUE ? 1e9F : (float) (from - y));
        screen(s);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
    }

    /** One quad over the whole screen, writing every pixel's depth. */
    private static void screen(ShaderInstance s) {
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        quad(s);
        RenderSystem.enableCull();
    }

    private static void quad(ShaderInstance s) {
        RenderSystem.setShader(() -> s);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(0, 0, 0);
        b.addVertex(1, 0, 0);
        b.addVertex(1, 1, 0);
        b.addVertex(0, 1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** A 32-bit float depth texture, as Distant Horizons' own is (a blit of depth needs matching formats). */
    private static void build(int w, int h) {
        releaseCut();
        cutWidth = w;
        cutHeight = h;
        cutTexture = GlStateManager._genTexture();
        RenderSystem.bindTexture(cutTexture);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT32F, w, h, 0, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, null);
        cutBuffer = GlStateManager.glGenFramebuffers();
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, cutBuffer);
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, cutTexture, 0);
        GL11.glDrawBuffer(GL11.GL_NONE); // depth only
        GL11.glReadBuffer(GL11.GL_NONE);
        farBuffer = GlStateManager.glGenFramebuffers();
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, farBuffer);
    }

    private static void releaseCut() {
        if (cutTexture == 0) return;
        GlStateManager._deleteTexture(cutTexture);
        GlStateManager._glDeleteFramebuffers(cutBuffer);
        GlStateManager._glDeleteFramebuffers(farBuffer);
        cutTexture = 0;
    }

    /** The buffers are the frame's size and only needed in a world. */
    private static void release() {
        if (near != null) near.destroyBuffers();
        near = null;
        releaseCut();
    }
}
