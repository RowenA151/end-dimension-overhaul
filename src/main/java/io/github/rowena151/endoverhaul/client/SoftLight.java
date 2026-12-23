package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * A flat round of light that stands in the ground is cut off by it at a straight line (the glow round an End Crystal on flat
 * End Stone). This draws such light so that it fades out before whatever it would cut into.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class SoftLight {
    private SoftLight() {}

    @Nullable
    private static ShaderInstance shader;
    /** The world's depth, copied: it can't be read while it is drawn against. */
    @Nullable
    private static RenderTarget copy;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        shader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("soft_light"), DefaultVertexFormat.POSITION_COLOR), s -> shader = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The soft light's shader did not load: light round End Crystals ends at the ground in a line", ex);
        }
        WaitingLight.shader(null);
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("nearer_depth"), DefaultVertexFormat.POSITION), WaitingLight::shader);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The clouds' depth shader did not load: under a shader pack a Wyrm's lit jaws show through clouds", ex);
        }
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            RenderTarget c = copy;
            copy = null;
            if (c != null) RenderSystem.recordRenderCall(c::destroyBuffers);
        });
    }

    /** Sets up {@link StarfallView#light}, but fading over {@code blocks} before the world as the bound target has it. */
    static void light(float blocks) {
        // inside its own picture a pack draws nothing with a shader it doesn't know
        ShaderInstance s = DeckMesh.shaderPackInUse() && !PackPass.afterPack() ? null : shader;
        if (s != null && blocks > 0) {
            int target = GlStateManager.getBoundFramebuffer();
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            if (copy == null || copy.isStencilEnabled() != main.isStencilEnabled()) {
                if (copy != null) copy.destroyBuffers();
                copy = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
                if (main.isStencilEnabled()) copy.enableStencil(); // a blit of depth needs matching formats
            } else if (copy.width != main.width || copy.height != main.height) copy.resize(main.width, main.height, Minecraft.ON_OSX);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
            GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
        }
        StarfallView.light();
        if (s == null || blocks <= 0) return;
        s.setSampler("DepthSampler", copy.getDepthTextureId());
        s.safeGetUniform("Soft").set(blocks);
        RenderSystem.setShader(() -> s);
    }
}
