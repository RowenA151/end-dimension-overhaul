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
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.config.SkyStormConfig;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The light on the storm clouds. {@link BreathSky} and {@link SkyStorms} draw their boxes into a layer of their own, each
 * face one flat colour; when that layer is laid over the world, this lights every pixel by the shape of the cloud round it
 * (folds between heaps go dark, crests catch the light), lets far clouds melt into the sky behind them, and thins a cloud
 * where it meets the land instead of cutting it off in a line, and before what stands close to the eye. All of it from the layer's own depth, so it costs the same
 * however many boxes there are, and looks the same after a shader pack.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class CloudLight {
    private CloudLight() {}

    @Nullable
    private static ShaderInstance shader, openShader;
    /** The world's depth without the clouds. */
    @Nullable
    private static RenderTarget solid;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        shader = openShader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("cloud_layer"), DefaultVertexFormat.POSITION), s -> shader = s);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("cloud_open"), DefaultVertexFormat.POSITION), s -> openShader = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The clouds' light did not load in full: they are laid over the world flat, or land lost in the fog cuts holes into them", ex);
        }
    }

    private static boolean on() {
        return shader != null && LookConfig.CLOUD_LIGHT.i() == 1;
    }

    /** Keeps the depth of the framebuffer {@code target}, {@code w} by {@code h}, before clouds are drawn; {@code stencil}: its depth has one too. */
    static void keep(int target, int w, int h, boolean stencil) {
        kept = false;
        hidden();
        if (!on() || LookConfig.CLOUD_CONTACT.get() <= 0 && LookConfig.CLOUD_NEAR_LAND.get() <= 0 && lost[3] <= 0 && SkyStormConfig.landShows() <= 0) return;
        kept = true;
        if (solid == null || solid.isStencilEnabled() != stencil) {
            if (solid != null) solid.destroyBuffers();
            solid = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            if (stencil) solid.enableStencil(); // a blit of depth needs matching formats
        } else if (solid.width != w || solid.height != h) solid.resize(w, h, Minecraft.ON_OSX);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, solid.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
    }

    /** Whether {@link #solid} holds this layer's world; the fog that hides far land from it: start, end, 1 for a cylinder of it, how much of it counts. */
    private static boolean kept;
    private static final float[] lost = new float[4];

    /** Reads that fog. In the deep layer, in a fluid and to the blind, land hides the clouds however thick it is. */
    private static void hidden() {
        lost[0] = RenderSystem.getShaderFogStart();
        lost[1] = RenderSystem.getShaderFogEnd();
        lost[2] = RenderSystem.getShaderFogShape() == FogShape.CYLINDER ? 1 : 0;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        lost[3] = DeepVeil.blind(camera) || camera.getFluidInCamera() != FogType.NONE ? 0 : 1 - CloseFog.deep();
        if (FarLand.airy()) { // over Distant Horizons' land the End's air does it instead
            lost[0] = FarLand.airStart();
            lost[1] = FarLand.airEnd();
            lost[2] = 0;
            lost[3] *= LookConfig.FAR_AIR.f();
        } else if (!(lost[1] < Minecraft.getInstance().gameRenderer.getDepthFar()) || lost[1] <= lost[0]) lost[3] = 0; // no fog
        else if (PackPass.afterPack()) lost[0] = Math.max(lost[0], lost[1] * 0.6F * (1 - CloseFog.allRound())); // some packs' own air closes in later than ours
        if (openShader == null) lost[3] = 0;
    }

    /** With the clouds' layer bound and the world's depth in it: takes out the land that the fog hides, so clouds are drawn behind it as well. */
    static void open() {
        ShaderInstance s = openShader;
        if (!kept || s == null || lost[3] <= 0) return;
        s.setSampler("SolidDepth", solid.getDepthTextureId());
        lost(s, true);
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> s);
        frame();
        RenderSystem.enableCull();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.colorMask(true, true, true, true);
    }

    /** What {@code lost_land.glsl} asks for; {@code counts}: whether land can be lost at all. */
    private static void lost(ShaderInstance s, boolean counts) {
        s.safeGetUniform("InverseMat").set(new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).invert());
        s.safeGetUniform("Lost").set(lost[0], lost[1], lost[2], counts ? lost[3] : 0);
        boolean air = FarLand.airy() && FarLand.place(s);
        s.safeGetUniform("AirCurve").set(air ? LookConfig.FAR_AIR_CURVE.f() : 0);
        float[] shut = air ? FarLand.closeFog() : null; // a storm's fog hides that land long before the air does
        if (shut != null) s.safeGetUniform("Shut").set(shut[0], shut[1], RenderSystem.getShaderFogShape() == FogShape.CYLINDER ? 1F : 0F);
        else s.safeGetUniform("Shut").set(0F, 0F, 0F);
        if (!air && solid != null) s.setSampler("FarSampler", solid.getDepthTextureId());
    }

    /** Draws over the whole frame. */
    private static void frame() {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(0, 0, 0);
        b.addVertex(1, 0, 0);
        b.addVertex(1, 1, 0);
        b.addVertex(0, 1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /**
     * Lays {@code layer} over the bound target at {@code opacity}, lit, with the blending {@link BreathSky#layLayer} has set and the
     * world's matrices still in place. Land up to half {@code shows} blocks off is seen through it, with {@code left} of the cloud before it (0: none). False if there is no light to lay it with: nothing is drawn then.
     */
    static boolean lay(RenderTarget layer, float opacity, float shows, float left) {
        ShaderInstance s = shader;
        if (!on() || s == null) return false;
        Matrix4f projection = RenderSystem.getProjectionMatrix();
        float contact = LookConfig.CLOUD_CONTACT.f();
        s.setSampler("CloudSampler", layer.getColorTextureId());
        s.setSampler("CloudDepth", layer.getDepthTextureId());
        s.setSampler("SolidDepth", solid == null ? layer.getDepthTextureId() : solid.getDepthTextureId());
        s.safeGetUniform("Focal").set(Math.abs(projection.m00()) * 0.5F, Math.abs(projection.m11()) * 0.5F);
        s.safeGetUniform("Opacity").set(opacity);
        s.safeGetUniform("Body").set(LookConfig.CLOUD_BODY.f());
        s.safeGetUniform("Soften").set(LookConfig.CLOUD_SOFTEN.f(), LookConfig.CLOUD_SOFTEN_SIZE.f());
        s.safeGetUniform("Relief").set(LookConfig.CLOUD_RELIEF_SIZE.f(), LookConfig.CLOUD_FOLDS.f(), LookConfig.CLOUD_CRESTS.f());
        // (wrapped, or the numbers grow too big for the graphics card to tell blocks apart)
        var eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        s.safeGetUniform("Billow").set(LookConfig.CLOUD_BILLOWS.f(), (float) (eye.x % 4096), (float) eye.y, (float) (eye.z % 4096));
        int crest = LookConfig.CLOUD_CREST_COLOUR.i();
        s.safeGetUniform("Crest").set((crest >> 16 & 255) / 255F, (crest >> 8 & 255) / 255F, (crest & 255) / 255F);
        s.safeGetUniform("Air").set(LookConfig.CLOUD_AIR.f());
        s.safeGetUniform("Contact").set(!kept ? 0 : contact);
        s.safeGetUniform("Near").set(!kept ? 0 : LookConfig.CLOUD_NEAR_LAND.f(), LookConfig.CLOUD_NEAR_LEFT.f());
        s.safeGetUniform("Shows").set(!kept ? 0 : shows, left);
        lost(s, kept);
        RenderSystem.setShader(() -> s);
        frame();
        return true;
    }

    /** Frees what is the frame's size: only needed in a world. */
    static void release() {
        RenderSystem.recordRenderCall(() -> {
            if (solid != null) solid.destroyBuffers();
            solid = null;
        });
    }
}
