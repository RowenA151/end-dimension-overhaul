package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.entity.Wyrm;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Wyrm's final model (GeckoLib); a falling Wyrm tumbles by its own fall animation. */
public class WyrmRenderer extends GeoEntityRenderer<Wyrm> implements QuickCubes<Wyrm> {
    public WyrmRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("wyrm"));
        shadowRadius = 0.5F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.WYRM_GLOW::get));
        addRenderLayer(new MawLight(this));
    }

    @Override
    protected float getDeathMaxRotation(Wyrm entity) {
        return 0.0F;
    }
}
