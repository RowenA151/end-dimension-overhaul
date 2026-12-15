package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.pond.TearCube;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * A Tear Cube's final model (GeckoLib): a translucent cube of dark violet tears round a slowly turning black core,
 * dripping. Scaled by its size and stretched as it hops, the way the slime renderer squishes a slime.
 */
public class TearCubeRenderer extends GeoEntityRenderer<TearCube> {
    public TearCubeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("tear_cube", "tear_cube", true));
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // the core's faint seams
        shadowRadius = 0.25F;
    }

    @Override
    public void preRender(PoseStack pose, TearCube cube, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, cube, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (isReRender) return;
        float size = cube.getSize();
        float squish = Mth.lerp(partialTick, cube.oSquish, cube.squish) / (size * 0.5F + 1.0F);
        float k = 1.0F / (squish + 1.0F);
        pose.scale(k * size, 1.0F / k * size, k * size);
    }

    @Override
    protected float getShadowRadius(TearCube cube) {
        return 0.25F * cube.getSize();
    }

    @Override
    protected float getDeathMaxRotation(TearCube cube) {
        return 0.0F; // it slumps flat by its own death animation
    }
}
