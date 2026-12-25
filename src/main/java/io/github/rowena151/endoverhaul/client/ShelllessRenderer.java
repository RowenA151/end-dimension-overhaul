package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * A Shellless Shulker's final model (GeckoLib): the soft body a shulker keeps inside its shell, on four stub feet, with
 * the pale dome of its head and a scrap of shell still stuck to it. It walks, leaps, bites and squeezes out of its
 * shell by its own animations.
 */
public class ShelllessRenderer extends GeoEntityRenderer<ShelllessShulker> implements QuickCubes<ShelllessShulker> {
    public ShelllessRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("shellless_shulker"));
        shadowRadius = 0.3F;
        new GroundFollow<ShelllessShulker>(GroundRig.SHELLLESS).sized(e -> 1).except(e -> e.isSplatted() || e.lodged()).on((NamedGeoModel<ShelllessShulker>) getGeoModel());
    }

    /** It lights up inside as it squashes down to leap. */
    @Override
    public void render(ShelllessShulker e, float yaw, float partial, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, LitWithin.light(e, "leap_windup", partial, light));
    }

    /** It slumps by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(ShelllessShulker e) {
        return 0.0F;
    }
}
