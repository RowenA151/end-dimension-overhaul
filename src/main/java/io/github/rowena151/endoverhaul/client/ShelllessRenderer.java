package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * A Shellless Shulker's final model (GeckoLib): the soft body a shulker keeps inside its shell, on four stub feet, with
 * the pale dome of its head and a scrap of shell still stuck to it. It walks, leaps, bites and squeezes out of its
 * shell by its own animations.
 */
public class ShelllessRenderer extends GeoEntityRenderer<ShelllessShulker> {
    public ShelllessRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("shellless_shulker"));
        shadowRadius = 0.3F;
    }

    /** It slumps by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(ShelllessShulker e) {
        return 0.0F;
    }
}
