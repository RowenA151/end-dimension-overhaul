package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** The loose shards circling a working Drift Crystal's gem (scripts/drift-crystal.py); the gem and cradle are the block's own model. */
public final class DriftCrystalRenderer implements BlockEntityRenderer<DriftCrystalBlockEntity> {
    private static final ModelResourceLocation RING = ModelResourceLocation.standalone(EndOverhaul.id("block/drift_crystal_ring"));

    public DriftCrystalRenderer(BlockEntityRendererProvider.Context ctx) {}

    static void models(ModelEvent.RegisterAdditional e) {
        e.register(RING);
    }

    @Override
    public void render(DriftCrystalBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !(state.getBlock() instanceof DriftCrystalBlock) || !DriftCrystalBlock.works(state)) return;
        // each crystal a little out of step with the next
        float now = be.getLevel().getGameTime() % 24_000L + partial + (be.getBlockPos().hashCode() & 255);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(state.getValue(DriftCrystalBlock.FACING).getRotation());
        pose.mulPose(Axis.YP.rotation(now * 0.03F % Mth.TWO_PI));
        pose.translate(-0.5, -0.5 + 0.05 * Mth.sin(now * 0.05F), -0.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, mc.getModelManager().getModel(RING),
                1, 1, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
    }
}
