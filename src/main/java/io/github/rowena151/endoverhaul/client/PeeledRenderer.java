package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.peeled.Peeled;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Peeled's final model (GeckoLib): an Enderman unwinding toward the First; where it would teleport, a stretched glimpse. */
public class PeeledRenderer extends GeoEntityRenderer<Peeled> implements QuickCubes<Peeled> {
    public PeeledRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("peeled"));
        shadowRadius = 0.5F;
    }

    @Override
    protected float getDeathMaxRotation(Peeled entity) {
        return 0.0F;
    }
}
