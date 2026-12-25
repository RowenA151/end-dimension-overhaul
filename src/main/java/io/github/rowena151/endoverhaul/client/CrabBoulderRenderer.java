package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.boss.CrabBoulder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** A lump of ground in the air, tumbling: one block, and smaller ones stuck to it. */
public class CrabBoulderRenderer extends EntityRenderer<CrabBoulder> {
    /** Each lump: where its middle is, and how big. */
    private static final float[][] LUMPS = {{0, 0, 0, 1.15F}, {0.55F, 0.2F, 0.1F, 0.65F}, {-0.5F, -0.25F, 0.25F, 0.7F}, {0.1F, 0.5F, -0.4F, 0.6F}, {-0.15F, -0.45F, -0.45F, 0.55F}, {0.2F, -0.1F, 0.6F, 0.5F}};
    private final BlockRenderDispatcher blocks;

    public CrabBoulderRenderer(EntityRendererProvider.Context c) {
        super(c);
        blocks = c.getBlockRenderDispatcher();
        shadowRadius = 0.8F;
    }

    @Override
    public void render(CrabBoulder b, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, b.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(b.getViewYRot(partial)));
        pose.mulPose(Axis.XP.rotationDegrees((b.tickCount + partial) * 11));
        for (float[] l : LUMPS) {
            pose.pushPose();
            pose.translate(l[0], l[1], l[2]);
            pose.scale(l[3], l[3], l[3]);
            pose.translate(-0.5, -0.5, -0.5);
            blocks.renderSingleBlock(b.block(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(b, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CrabBoulder b) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
