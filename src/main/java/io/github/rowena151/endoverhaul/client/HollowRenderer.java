package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Stand-in art for the Hollow: the First's frame, see-through and thinning as it fades, loosened (a slow sway and a
 * slack, longer body) unless a mote has steadied it.
 */
public class HollowRenderer extends MobRenderer<Hollow, EndermanModel<Hollow>> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/the_first.png");

    public HollowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new EndermanModel<>(ctx.bakeLayer(ModelLayers.ENDERMAN)), 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(Hollow h) {
        return TEXTURE;
    }

    @Override
    protected @Nullable RenderType getRenderType(Hollow h, boolean bodyVisible, boolean translucent, boolean glowing) {
        return bodyVisible || translucent ? RenderType.entityTranslucent(TEXTURE) : null;
    }

    @Override
    public void render(Hollow h, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float alpha = h.steady() ? 0.75F : Mth.lerp(h.fade(), 0.6F, 0.12F);
        super.render(h, yaw, partial, pose, type -> new Faded(buffers.getBuffer(type), alpha), light);
    }

    @Override
    protected void scale(Hollow h, PoseStack pose, float partial) {
        float loose = h.steady() ? 0.1F : 0.3F + h.fade() * 0.5F;
        float t = h.tickCount + partial;
        pose.scale(1.0F - 0.1F * loose, 1.15F + 0.15F * loose, 1.0F);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(t * 0.05F) * 6 * loose));
    }

    /** Multiplies every vertex's alpha. */
    private record Faded(VertexConsumer to, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(r, g, b, (int) (a * alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
