package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pond.TearCube;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * A Tear Cube's final model (GeckoLib): a translucent cube of dark violet tears round a slowly turning black core,
 * dripping. Scaled by its size and stretched as it hops, the way the slime renderer squishes a slime.
 */
public class TearCubeRenderer extends GeoEntityRenderer<TearCube> implements QuickCubes<TearCube> {
    /** Half water or more: its shell turns abyss cyan (scripts/models/tear_cube_water.py). */
    private static final ResourceLocation WATERY = EndOverhaul.id("textures/entity/tear_cube_water.png");

    public TearCubeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<TearCube>("tear_cube", "tear_cube", true) {
            @Override
            public ResourceLocation getTextureResource(TearCube cube) {
                return cube.looksWatery() ? WATERY : super.getTextureResource(cube);
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // the core's faint seams
        shadowRadius = 0.25F;
    }

    @Override
    public void preRender(PoseStack pose, TearCube cube, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, cube, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (isReRender) return;
        float size = cube.shownSize(partialTick);
        float squish = Mth.lerp(partialTick, cube.oSquish, cube.squish) / (size * 0.5F + 1.0F);
        float k = 1.0F / (squish + 1.0F);
        pose.scale(k * size, 1.0F / k * size, k * size);
    }

    /** It lights up inside as it gathers for a slam. */
    @Override
    public void render(TearCube e, float yaw, float partial, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, LitWithin.light(e, "slam_windup", partial, light));
    }

    @Override
    protected float getShadowRadius(TearCube cube) {
        return 0.25F * cube.shownSize(1.0F);
    }

    @Override
    protected float getDeathMaxRotation(TearCube cube) {
        return 0.0F; // it slumps flat by its own death animation
    }
}
