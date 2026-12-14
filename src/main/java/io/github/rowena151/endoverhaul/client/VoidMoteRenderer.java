package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A Void Mote is a full-bright billboard that pulses slowly; no model. */
public class VoidMoteRenderer extends EntityRenderer<VoidMote> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "textures/entity/void_mote.png");
    private static final RenderType RENDER_TYPE = RenderType.entityTranslucentEmissive(TEXTURE);

    public VoidMoteRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0;
    }

    @Override
    protected int getBlockLightLevel(VoidMote mote, BlockPos pos) {
        return 15;
    }

    @Override
    public void render(VoidMote mote, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = mote.tickCount + partial + mote.getId() * 7;
        float scale = 0.55F + 0.1F * Mth.sin(t * 0.15F);
        pose.pushPose();
        pose.translate(0, 0.15, 0);
        pose.scale(scale, scale, scale);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        PoseStack.Pose last = pose.last();
        VertexConsumer vc = buffers.getBuffer(RENDER_TYPE);
        int alpha = (int) (255 * mote.fade(partial));
        int colour = (alpha << 24) | 0xFFFFFF;
        vertex(vc, last, colour, 0, 0, 0, 1);
        vertex(vc, last, colour, 1, 0, 1, 1);
        vertex(vc, last, colour, 1, 1, 1, 0);
        vertex(vc, last, colour, 0, 1, 0, 0);
        pose.popPose();
        super.render(mote, yaw, partial, pose, buffers, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, int colour, float x, float y, int u, int v) {
        vc.addVertex(pose, x - 0.5F, y - 0.5F, 0)
                .setColor(colour)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(VoidMote mote) {
        return TEXTURE;
    }
}
