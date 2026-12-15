package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.entity.TheFirst;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The First's final model (GeckoLib): the long reach of each stride, the bowed mourning, the slip out of phase. */
public class TheFirstRenderer extends GeoEntityRenderer<TheFirst> {
    public TheFirstRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("the_first"));
        shadowRadius = 0.4F;
    }

    /** It falls by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(TheFirst first) {
        return 0.0F;
    }
}
