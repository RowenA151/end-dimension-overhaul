package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * A Chorus Crawler's final model (GeckoLib): segmented and many-legged in a popped-chorus husk, its joints glowing
 * faintly violet, no eyes to speak of. Its abdomen swells when it carries a load. A nymph is half size and pale.
 */
public class ChorusCrawlerRenderer extends GeoEntityRenderer<ChorusCrawler> {
    private static final ResourceLocation NYMPH = EndOverhaul.id("textures/entity/chorus_crawler_nymph.png");

    public ChorusCrawlerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("chorus_crawler") {
            @Override
            public ResourceLocation getTextureResource(ChorusCrawler c) {
                return c.isBaby() ? NYMPH : super.getTextureResource(c);
            }

            @Override
            public void setCustomAnimations(ChorusCrawler c, long instanceId, AnimationState<ChorusCrawler> state) {
                super.setCustomAnimations(c, instanceId, state);
                // Set every frame: the bone is shared by every Crawler, and no animation moves it.
                float k = c.isFull() ? 1.35F : 1.0F;
                getBone("abdomen_swell").ifPresent(b -> b.updateScale(k, k * 0.95F, k));
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.3F;
    }

    @Override
    protected float getShadowRadius(ChorusCrawler c) {
        return c.isBaby() ? 0.15F : 0.3F;
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack pose, ChorusCrawler c, software.bernie.geckolib.cache.object.BakedGeoModel model,
            net.minecraft.client.renderer.MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, c, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender && c.isBaby()) pose.scale(0.55F, 0.55F, 0.55F);
    }

    @Override
    protected float getDeathMaxRotation(ChorusCrawler c) {
        return 0.0F; // it curls over by its own death animation
    }
}
