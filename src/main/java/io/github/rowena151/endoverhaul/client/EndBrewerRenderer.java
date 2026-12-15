package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Stand-in End Brewer: legs and stopper solid, the bulb glass, its liquid tinted with the potion it brews or holds. */
public class EndBrewerRenderer extends MobRenderer<EndBrewer, EndBrewerModel> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/end_brewer.png");

    public EndBrewerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new EndBrewerModel(ctx.bakeLayer(EndBrewerModel.LAYER)), 0.4F);
        addLayer(new Liquid(this));
    }

    @Override
    public ResourceLocation getTextureLocation(EndBrewer entity) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(EndBrewer entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return bodyVisible || translucent ? RenderType.entityTranslucent(TEXTURE) : super.getRenderType(entity, bodyVisible, translucent, glowing);
    }

    @Override
    protected void scale(EndBrewer entity, PoseStack pose, float partialTick) {
        float s = entity.renderScale();
        pose.scale(s, s, s);
    }

    @Override
    public void render(EndBrewer entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        model.liquid().visible = false; // drawn by the layer, tinted
        super.render(entity, yaw, partialTicks, pose, buffers, light);
        model.liquid().visible = true;
    }

    private static class Liquid extends RenderLayer<EndBrewer, EndBrewerModel> {
        Liquid(RenderLayerParent<EndBrewer, EndBrewerModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, EndBrewer brewer, float limbSwing, float limbSwingAmount,
                float partialTick, float age, float netHeadYaw, float headPitch) {
            if (brewer.isInvisible()) return;
            EndBrewerModel m = getParentModel();
            m.liquid().visible = true;
            pose.pushPose();
            m.root().translateAndRotate(pose);
            m.bulb().translateAndRotate(pose);
            int color = 0xD0000000 | (brewer.liquidColor() & 0xFFFFFF);
            m.liquid().render(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light,
                    LivingEntityRenderer.getOverlayCoords(brewer, 0.0F), color);
            pose.popPose();
        }
    }
}
