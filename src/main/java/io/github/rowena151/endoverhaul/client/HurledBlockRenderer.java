package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.endfolk.HurledBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** The block an Enderman threw, tumbling over in the way it flies. */
public final class HurledBlockRenderer extends EntityRenderer<HurledBlock> {
    private static final float SIZE = 0.8F;
    private final BlockRenderDispatcher blocks;

    public HurledBlockRenderer(EntityRendererProvider.Context c) {
        super(c);
        blocks = c.getBlockRenderDispatcher();
        shadowRadius = 0.4F;
    }

    @Override
    public void render(HurledBlock b, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, b.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(b.getViewYRot(partial)));
        pose.mulPose(Axis.XP.rotationDegrees((b.tickCount + partial) * 17));
        pose.scale(SIZE, SIZE, SIZE);
        pose.translate(-0.5, -0.5, -0.5);
        blocks.renderSingleBlock(b.block(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(b, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HurledBlock b) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
