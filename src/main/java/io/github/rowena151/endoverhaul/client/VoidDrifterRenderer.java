package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.mount.MountMath;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Void Drifter's final model (GeckoLib), translucent so the void shows through; the large kind is three times the size. */
public class VoidDrifterRenderer extends GeoEntityRenderer<VoidDrifter> {
    public VoidDrifterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("void_drifter", "void_drifter", true) {
            @Override
            public void setCustomAnimations(VoidDrifter d, long id, AnimationState<VoidDrifter> state) {
                super.setCustomAnimations(d, id, state);
                // The falling clip is a nose-dive. Under riders a fall is a glide, and nose down its tail stood between
                // them and the camera: it stays near level, and tips over as they dive.
                double drop = d.yo - d.getY();
                if (d.isVehicle() && d.inAir() && drop > 0)
                    easePitch((float) (GLIDE_PITCH + (1.0 - GLIDE_PITCH) * MountMath.share(drop, 0.3, 1.5)), "root");
            }
        });
        addRenderLayer(new SaddleLayer<>(this, "void_drifter"));
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.DRIFTER_GLOW::get)); // its markings, over its dark pool
    }

    /** The share of its falling pitch a ridden one shows in a level glide. */
    private static final double GLIDE_PITCH = 0.25;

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
