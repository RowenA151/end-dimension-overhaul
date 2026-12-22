package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.hollow.Hollow;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/** The Hollow's final model (GeckoLib), translucent and thinning as it fades unless a mote has steadied it. */
public class HollowRenderer extends GeoEntityRenderer<Hollow> implements QuickCubes<Hollow> {
    public HollowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("hollow", "hollow", true));
        shadowRadius = 0.0F;
    }

    @Override
    public Color getRenderColor(Hollow h, float partialTick, int packedLight) {
        float alpha = h.steady() ? 0.75F : Mth.lerp(h.fade(), 0.6F, 0.12F);
        Color base = super.getRenderColor(h, partialTick, packedLight); // keeps GeckoLib's own invisibility fade
        return Color.ofARGB((int) (base.getAlpha() * alpha), base.getRed(), base.getGreen(), base.getBlue());
    }

    @Override
    protected float getDeathMaxRotation(Hollow entity) {
        return 0.0F;
    }
}
