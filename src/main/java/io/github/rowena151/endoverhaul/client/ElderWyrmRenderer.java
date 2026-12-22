package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Elder Wyrm (GeckoLib, scripts/models/elder_wyrm.py): a long, pale, frilled Wyrm with a saddle plate behind its neck. */
public class ElderWyrmRenderer extends GeoEntityRenderer<ElderWyrm> implements QuickCubes<ElderWyrm> {
    public ElderWyrmRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>(ElderWyrm.MODEL));
        shadowRadius = 1.1F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.WYRM_GLOW::get));
    }

    @Override
    protected float getDeathMaxRotation(ElderWyrm entity) {
        return 0.0F; // it sinks and uncoils by its own death clip
    }
}
