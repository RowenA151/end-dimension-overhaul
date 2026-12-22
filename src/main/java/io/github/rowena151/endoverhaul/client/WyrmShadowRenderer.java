package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** A Wyrm's shadow (GeckoLib), translucent: smaller and fainter than the Wyrm that cast it. */
public class WyrmShadowRenderer extends GeoEntityRenderer<WyrmShadow> implements QuickCubes<WyrmShadow> {
    public WyrmShadowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("wyrm_shadow", "wyrm_shadow", true));
        shadowRadius = 0.0F; // a shadow casts none
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.WYRM_GLOW::get));
    }

    /** Pitched with its dive, as vanilla's phantom is. */
    @Override
    protected void applyRotations(WyrmShadow shadow, com.mojang.blaze3d.vertex.PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(shadow, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(net.minecraft.util.Mth.lerp(partialTick, shadow.xRotO, shadow.getXRot())));
    }

    @Override
    protected float getDeathMaxRotation(WyrmShadow entity) {
        return 0.0F;
    }
}
