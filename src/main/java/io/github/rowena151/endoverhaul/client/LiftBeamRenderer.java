package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.lift.LiftPadBlock;
import io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** A powered Lift Pad's column: a thin, pale End Rod beam up its free height (vanilla's beacon beam, narrowed). */
public final class LiftBeamRenderer implements BlockEntityRenderer<LiftPadBlockEntity> {
    private static final ResourceLocation BEAM = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    private static final int COLOUR = 0xEEE0FF;

    public LiftBeamRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(LiftPadBlockEntity pad, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (pad.getLevel() == null || pad.height() <= 0) return;
        var state = pad.getBlockState();
        if (!state.hasProperty(LiftPadBlock.POWERED) || !state.getValue(LiftPadBlock.POWERED)) return;
        var f = io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity.facing(state);
        pose.pushPose();
        if (f != net.minecraft.core.Direction.UP) {
            // A turned pad's beam: the beacon beam drawn up, turned to the pad's facing about its centre.
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(f.getRotation());
            pose.translate(-0.5F, -0.5F, -0.5F);
        }
        BeaconRenderer.renderBeaconBeam(pose, buffers, BEAM, partialTick, 0.5F, pad.getLevel().getGameTime(), 1, pad.height(), COLOUR, 0.06F, 0.16F);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(LiftPadBlockEntity pad) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(LiftPadBlockEntity pad) {
        var p = pad.getBlockPos();
        return new AABB(p).minmax(new AABB(p.relative(io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity.facing(pad.getBlockState()), pad.height() + 1)));
    }
}
