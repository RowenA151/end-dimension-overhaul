package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * A Tear Frog's final model (GeckoLib): narrow and long, hind legs too long for it, skin of dark glass with the void
 * inside, two small violet eyes that glow. One skin per colour.
 */
public class TearFrogRenderer extends GeoEntityRenderer<TearFrog> implements QuickCubes<TearFrog> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[TearFrog.Colour.values().length];

    static {
        for (TearFrog.Colour c : TearFrog.Colour.values()) TEXTURES[c.ordinal()] = EndOverhaul.id("textures/entity/tear_frog_" + c.id() + ".png");
    }

    public TearFrogRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("tear_frog", "tear_frog_violet", true) {
            @Override
            public ResourceLocation getTextureResource(TearFrog frog) {
                return TEXTURES[frog.colour().ordinal()];
            }
        });
        addRenderLayer(new MaskGlowLayer<>(this));
        shadowRadius = 0.3F;
        new GroundFollow<TearFrog>(GroundRig.TEAR_FROG).sized(f -> 1).on((NamedGeoModel<TearFrog>) getGeoModel());
    }

    @Override
    protected float getDeathMaxRotation(TearFrog frog) {
        return 0.0F; // it rolls over by its own death animation
    }
}
