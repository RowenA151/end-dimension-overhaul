package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Threshold Keeper's final model (GeckoLib): end stone, chains and the Eye's keystone. */
public class ThresholdKeeperRenderer extends GeoEntityRenderer<ThresholdKeeper> implements QuickCubes<ThresholdKeeper> {
    public ThresholdKeeperRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.9F;
        addRenderLayer(new GlowLayer<>(this, () -> 0.0).of("threshold_keeper_chain").flaring((k, partial) -> k.chainGlow(partial) * LookConfig.GLOW_FLARE.f()));
        addRenderLayer(new GlowLayer<>(this, () -> 0.0).of("threshold_keeper_eye").flaring((k, partial) -> k.eyeGlow(partial) * LookConfig.GLOW_FLARE.f()));
    }

    /** It falls by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(ThresholdKeeper keeper) {
        return 0.0F;
    }

    public static class Model extends GeoModel<ThresholdKeeper> {
        private static final ResourceLocation GEO = EndOverhaul.id("geo/threshold_keeper.geo.json"),
                TEXTURE = EndOverhaul.id("textures/entity/threshold_keeper.png"),
                ANIMATIONS = EndOverhaul.id("animations/threshold_keeper.animation.json");

        @Override
        public ResourceLocation getModelResource(ThresholdKeeper keeper) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(ThresholdKeeper keeper) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(ThresholdKeeper keeper) {
            return ANIMATIONS;
        }

        @Override
        public void setCustomAnimations(ThresholdKeeper e, long instanceId, software.bernie.geckolib.animation.AnimationState<ThresholdKeeper> state) {
            super.setCustomAnimations(e, instanceId, state);
            ClipEase.apply(this, e, instanceId, state);
            LifeLayer.apply(this, e, instanceId, state, "threshold_keeper");
            getBone("chain_1").ifPresent(b -> { // thrown, it is out there (chain/ChainShot), not in its hand
                b.setHidden(e.chainThrown());
                b.setChildrenHidden(e.chainThrown());
            });
        }
    }
}
