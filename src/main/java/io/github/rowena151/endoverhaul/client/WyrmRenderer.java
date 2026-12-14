package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Stand-in art until the model pass (see {@link WyrmModel}); a falling Wyrm tumbles nose-down. */
public class WyrmRenderer extends MobRenderer<Wyrm, WyrmModel> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/wyrm.png");

    public WyrmRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WyrmModel(ctx.bakeLayer(WyrmModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(Wyrm entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(Wyrm entity, PoseStack pose, float partialTick) {
        pose.scale(1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void setupRotations(Wyrm entity, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(entity, pose, bob, yBodyRot, partialTick, scale);
        if (entity.isFalling()) pose.mulPose(Axis.XP.rotationDegrees(-60.0F));
        else pose.translate(0.0F, 0.08F * Mth.sin(0.06F * bob), 0.0F);
    }
}
