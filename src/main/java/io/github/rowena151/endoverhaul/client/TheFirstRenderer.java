package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Stand-in art for the First until the model pass: the Enderman's frame, taller and darker, stretched forward through
 * the reach of each stride and snapping back as the body follows; at rest it now and then slips briefly out of phase.
 */
public class TheFirstRenderer extends MobRenderer<TheFirst, EndermanModel<TheFirst>> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/the_first.png");

    public TheFirstRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new EndermanModel<>(ctx.bakeLayer(ModelLayers.ENDERMAN)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(TheFirst entity) {
        return TEXTURE;
    }

    @Override
    public void render(TheFirst e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean moving = e.walkAnimation.speed(partial) > 0.05F;
        pose.pushPose();
        if (!moving && !e.mourning()) {
            // Out of phase: a few ticks in every hundred or so, a small offset sideways.
            long h = (e.getId() * 31L + e.tickCount / 4) * 0x9E3779B97F4A7C15L;
            if (((h >>> 40) & 31) == 0) pose.translate(((h >>> 20) & 7) / 28.0 - 0.125, 0, ((h >>> 10) & 7) / 28.0 - 0.125);
        }
        super.render(e, yaw, partial, pose, buffers, light);
        pose.popPose();
    }

    @Override
    protected void scale(TheFirst e, PoseStack pose, float partial) {
        float s = TheFirst.stretch(e.level().getGameTime() + e.getId(), partial, e.walkAnimation.speed(partial) > 0.05F);
        // Taller than an Enderman; the reach lengthens the body forward and thins it.
        pose.scale(1.0F - 0.12F * s, 1.15F + 0.1F * s, 1.0F + 0.45F * s);
        pose.translate(0, 0, -0.15F * s);
        if (e.mourning()) pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(Mth.sin(e.tickCount * 0.02F) * 2 + 12));
    }
}
