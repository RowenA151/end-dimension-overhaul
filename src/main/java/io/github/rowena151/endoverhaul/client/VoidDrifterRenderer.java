package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Void Drifter's final model (GeckoLib), translucent so the void shows through; the large kind is three times the size. */
public class VoidDrifterRenderer extends GeoEntityRenderer<VoidDrifter> {
    public VoidDrifterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("void_drifter", "void_drifter", true));
        addRenderLayer(new SaddleLayer<>(this, "void_drifter"));
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.DRIFTER_GLOW::get)); // its markings, over its dark pool
    }

    @Override
    public void render(VoidDrifter entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float s = entity.isLarge() ? 3.0F : 1.0F;
        scaleWidth = s;
        scaleHeight = s;
        shadowRadius = entity.isLarge() ? 1.0F : 0.3F;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** It sinks by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(VoidDrifter entity) {
        return 0.0F;
    }
}
