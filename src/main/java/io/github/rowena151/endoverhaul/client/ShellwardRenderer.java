package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.entity.Shellward;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Shellward (2026-12-17): a code-made GeckoLib model (scripts/models/shellward.py), its Eye glowing. */
public class ShellwardRenderer extends GeoEntityRenderer<Shellward> {
    public ShellwardRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("shellward"));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.5F;
    }

    @Override
    protected float getDeathMaxRotation(Shellward ward) {
        return 0.0F; // it settles by its own death animation
    }
}
