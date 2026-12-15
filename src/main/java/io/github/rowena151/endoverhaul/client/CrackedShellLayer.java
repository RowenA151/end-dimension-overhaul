package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.shellless.CrackedShells;
import net.minecraft.client.model.ShulkerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Shulker;

/** The cracks over a Decaying City shulker's shell: the shulker's own model again, with a mostly clear cracks texture. */
public final class CrackedShellLayer extends RenderLayer<Shulker, ShulkerModel<Shulker>> {
    private static final ResourceLocation CRACKS = EndOverhaul.id("textures/entity/shulker_cracks.png");

    public CrackedShellLayer(RenderLayerParent<Shulker, ShulkerModel<Shulker>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Shulker s, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (s.isInvisible() || !CrackedShells.cracked(s)) return;
        // The shulker draws with a polygon offset (its z-offset cutout type); the cracks use the same, or they sink behind it.
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCullZOffset(CRACKS));
        getParentModel().renderToBuffer(pose, vc, light, net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(s, 0.0F));
    }
}
