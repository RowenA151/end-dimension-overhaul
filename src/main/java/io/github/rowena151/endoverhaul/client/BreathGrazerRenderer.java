package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Breath Grazer's final model (GeckoLib, v5). */
public class BreathGrazerRenderer extends GeoEntityRenderer<BreathGrazer> {
    public BreathGrazerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.6F;
    }

    @Override
    protected float getDeathMaxRotation(BreathGrazer grazer) {
        return 0.0F; // it sinks by its own death animation
    }

    public static class Model extends GeoModel<BreathGrazer> {
        private static final ResourceLocation GEO = EndOverhaul.id("geo/breath_grazer.geo.json"),
                TEXTURE = EndOverhaul.id("textures/entity/breath_grazer.png"),
                ANIMATIONS = EndOverhaul.id("animations/breath_grazer.animation.json");

        @Override
        public ResourceLocation getModelResource(BreathGrazer g) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(BreathGrazer g) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(BreathGrazer g) {
            return ANIMATIONS;
        }
    }
}
