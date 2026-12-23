package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlockEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;

/** End Remastered's eye in a Threshold frame's socket, with that mod's own art for a placed eye, where vanilla's Eye would sit. */
public class ThresholdFrameRenderer implements BlockEntityRenderer<ThresholdFrameBlockEntity> {
    private final ModelPart eye;

    public ThresholdFrameRenderer(BlockEntityRendererProvider.Context ctx) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("eye", CubeListBuilder.create().texOffs(0, 0).addBox(-4, 13, -4, 8, 3, 8), PartPose.ZERO);
        eye = LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    @Override
    public void render(ThresholdFrameBlockEntity frame, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ResourceLocation id = frame.eye();
        if (id == null || !frame.getBlockState().getValue(ThresholdFrameBlock.OTHER_EYE)) return;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        eye.render(pose, new Material(TextureAtlas.LOCATION_BLOCKS, id.withPrefix("block/eyes/")).buffer(buffers, RenderType::entitySolid), light, overlay);
        pose.popPose();
    }
}
