package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/**
 * The End Brewer's and the Ingestor's final models (GeckoLib). The glass is translucent; the liquid bone is painted pale
 * and drawn tinted with the potion it brews or the culture it grows. An Ingestor's seed floats in its sac.
 */
public class EndBrewerRenderer<T extends EndBrewer> extends GeoEntityRenderer<T> {
    private EndBrewerRenderer(EntityRendererProvider.Context ctx, String model, float shadow) {
        super(ctx, new NamedGeoModel<>(model, model, true));
        shadowRadius = shadow;
    }

    public static EndBrewerRenderer<EndBrewer> brewer(EntityRendererProvider.Context ctx) {
        return new EndBrewerRenderer<>(ctx, "end_brewer", 0.4F);
    }

    public static EndBrewerRenderer<Ingestor> ingestor(EntityRendererProvider.Context ctx) {
        EndBrewerRenderer<Ingestor> r = new EndBrewerRenderer<>(ctx, "ingestor", 1.4F);
        r.addRenderLayer(new software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer<>(r)); // its throat and eyes
        r.addRenderLayer(new BlockAndItemGeoLayer<>(r) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, Ingestor ingestor) {
                return "culture".equals(bone.getName()) ? ingestor.seed() : null;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, Ingestor ingestor) {
                return ItemDisplayContext.GROUND;
            }

            @Override
            protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, Ingestor ingestor, MultiBufferSource buffers,
                    float partialTick, int light, int overlay) {
                pose.pushPose();
                float t = ingestor.tickCount + partialTick;
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(t * 1.5F));
                pose.translate(0, Math.sin(t / 20.0) * 0.08, 0);
                pose.scale(1.6F, 1.6F, 1.6F);
                super.renderStackForBone(pose, bone, stack, ingestor, buffers, partialTick, light, overlay);
                pose.popPose();
            }
        });
        return r;
    }

    @Override
    protected float getDeathMaxRotation(T entity) {
        return 0.0F; // it slumps by its own death animation
    }

    @Override
    public void preRender(PoseStack pose, T brewer, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, brewer, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (isReRender) return;
        float s = brewer instanceof Ingestor ? 1.0F : brewer.renderScale() * (brewer.isBaby() ? 0.5F : 1.0F);
        pose.scale(s, s, s);
    }

    @Override
    public void render(T brewer, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(brewer, yaw, partialTick, pose, buffers, light);
        if (brewer instanceof Ingestor i && i.pourTo() instanceof net.minecraft.world.phys.Vec3 to) PourStream.draw(i, to, partialTick, pose, buffers, light);
    }

    @Override
    public void renderRecursively(PoseStack pose, T brewer, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        if ("liquid".equals(bone.getName())) {
            // Tint the liquid (and the bubbles or swirls in it) with what it brews or grows; the bones below inherit it.
            int rgb = brewer.liquidColor();
            colour = net.minecraft.util.FastColor.ARGB32.multiply(colour, 0xFF000000 | rgb);
        }
        super.renderRecursively(pose, brewer, bone, renderType, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }
}
