package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Light in the open air that waits for the shader pack to finish the frame. Inside it a pack paints its sky over such light, or
 * draws faint colour as a dense white screen (the Onlooker's beam under Complementary). Quads, seen from the eye, that only add.
 */
final class WaitingLight {
    private WaitingLight() {}

    /** A corner of light, from the eye. */
    private record Corner(Vector3f at, float r, float g, float b) {}

    private static final List<Corner> WAITING = new ArrayList<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
                WAITING.clear();
                clouded = false;
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> release());
        PackPass.replay(WaitingLight::draw);
    }

    /** Whether what is drawn now should wait: a pack draws the world, and not a picture in a screen. */
    static boolean waits() {
        return PackGlow.world() && PackPass.packToCome();
    }

    /** One corner, four to a face, for this frame's end. */
    static void add(Vector3f at, float r, float g, float b) {
        WAITING.add(new Corner(at, r, g, b));
    }

    /** Where to draw light in vanilla's {@link RenderType#lightning}: its own buffer, or what waits; null while a pack draws its shadows. */
    @Nullable
    static VertexConsumer lightning(MultiBufferSource buffers) {
        if (!waits()) return buffers.getBuffer(RenderType.lightning());
        return DeckMesh.shadowPass() ? null : new Waiting();
    }

    /** Takes a corner's place, then its colour. */
    private static final class Waiting implements VertexConsumer {
        private Vector3f at;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            at = new Vector3f(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            float a = alpha / 65025F;
            add(at, red * a, green * a, blue * a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    private static void draw(RenderLevelStageEvent e) {
        if (WAITING.isEmpty() || !PackPass.afterPack()) return;
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        for (Corner c : WAITING) {
            // light is added, so it fades to black in the fog, as vanilla's does
            float t = Mth.clamp((c.at().length() - start) / Math.max(0.01F, end - start), 0, 1), left = 1 - t * t * (3 - 2 * t);
            out.addVertex(c.at().x, c.at().y, c.at().z).setColor(c.r() * left, c.g() * left, c.b() * left, 1); // (a corner without any opacity is not drawn)
        }
        WAITING.clear();
        MeshData mesh = out.build();
        if (mesh == null) return;
        if (!clouded || near == null) {
            draw(mesh);
            return;
        }
        int target = GlStateManager.getBoundFramebuffer();
        near.bindWrite(true);
        draw(mesh);
        bind(target);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        BreathSky.layPlain(near, 1);
        BreathSky.afterLayer();
    }

    private static void bind(int target) {
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
        GlStateManager._viewport(0, 0, near.width, near.height);
    }

    /** The nearest depth of the world and this frame's clouds, which lie over the frame without leaving any in it; the light is drawn here first. */
    @Nullable
    private static RenderTarget near;
    /** Whether {@link #near} holds this frame's. */
    private static boolean clouded;
    @Nullable
    private static ShaderInstance nearer;

    static void shader(@Nullable ShaderInstance s) {
        nearer = s;
    }

    /** Clouds with their depth in {@code layer} were just laid over {@code target}, which is bound: light that waits is hidden behind them. */
    static void behind(int target, RenderTarget layer) {
        ShaderInstance s = nearer;
        if (WAITING.isEmpty() || !PackPass.afterPack() || s == null) return;
        int w = layer.width, h = layer.height;
        if (near == null || near.isStencilEnabled() != layer.isStencilEnabled()) {
            if (near != null) near.destroyBuffers();
            near = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            if (layer.isStencilEnabled()) near.enableStencil(); // a blit of depth needs matching formats
            near.setClearColor(0, 0, 0, 0);
        } else if (near.width != w || near.height != h) near.resize(w, h, Minecraft.ON_OSX);
        if (!clouded) {
            near.clear(Minecraft.ON_OSX);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, near.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
            clouded = true;
        }
        near.bindWrite(true);
        s.setSampler("DepthSampler", layer.getDepthTextureId());
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LESS);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> s);
        CloudLight.frame();
        RenderSystem.enableCull();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.colorMask(true, true, true, true);
        bind(target);
    }

    private static void release() {
        RenderTarget n = near;
        near = null;
        clouded = false;
        if (n != null) RenderSystem.recordRenderCall(n::destroyBuffers);
    }

    private static void draw(MeshData mesh) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
