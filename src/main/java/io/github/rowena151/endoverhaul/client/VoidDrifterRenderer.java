package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import net.minecraft.client.model.SalmonModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Stand-in art until the model pass: the salmon's frame, three times the size for the large kind, translucent so the
 * void shows through, and drifting with a slow sway instead of a fish's wiggle.
 */
public class VoidDrifterRenderer extends MobRenderer<VoidDrifter, SalmonModel<VoidDrifter>> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/void_drifter.png");

    public VoidDrifterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SalmonModel<>(ctx.bakeLayer(ModelLayers.SALMON)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(VoidDrifter entity) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(VoidDrifter entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return bodyVisible || translucent ? RenderType.entityTranslucent(getTextureLocation(entity)) : super.getRenderType(entity, bodyVisible, translucent, glowing);
    }

    @Override
    protected void scale(VoidDrifter entity, PoseStack pose, float partialTick) {
        float s = entity.isLarge() ? 3.0F : 1.0F;
        pose.scale(s, s, s);
        shadowRadius = entity.isLarge() ? 1.0F : 0.3F;
    }

    @Override
    protected void setupRotations(VoidDrifter entity, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(entity, pose, bob, yBodyRot, partialTick, scale);
        pose.mulPose(Axis.YP.rotationDegrees(3.0F * Mth.sin(0.08F * bob)));
        pose.mulPose(Axis.ZP.rotationDegrees(4.0F * Mth.sin(0.05F * bob + 1.3F)));
        pose.translate(0.0F, 0.0F, -0.4F);
    }
}
