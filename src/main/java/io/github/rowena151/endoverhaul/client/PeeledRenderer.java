package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.peeled.Peeled;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Peeled's final model (GeckoLib): an Enderman unwinding toward the First; where it would teleport, a stretched glimpse. */
public class PeeledRenderer extends GeoEntityRenderer<Peeled> implements QuickCubes<Peeled> {
    public PeeledRenderer(EntityRendererProvider.Context ctx) {
        this(ctx, "peeled");
    }

    /** The Hushed Peeled: the same body under sculk that glows. */
    public static PeeledRenderer hushed(EntityRendererProvider.Context ctx) {
        PeeledRenderer r = new PeeledRenderer(ctx, "hushed_peeled");
        r.addRenderLayer(new MaskGlowLayer<>(r));
        return r;
    }

    private PeeledRenderer(EntityRendererProvider.Context ctx, String model) {
        super(ctx, new NamedGeoModel<>("peeled", model, model, false));
        shadowRadius = 0.5F;
        new GroundFollow<Peeled>(GroundRig.PEELED).sized(e -> 1).on((NamedGeoModel<Peeled>) getGeoModel());
    }

    @Override
    protected float getDeathMaxRotation(Peeled entity) {
        return 0.0F;
    }
}
