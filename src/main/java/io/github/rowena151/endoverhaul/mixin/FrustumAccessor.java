package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import org.joml.FrustumIntersection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The view itself, for {@code client.TallCull}. */
@Mixin(Frustum.class)
public interface FrustumAccessor {
    @Accessor("intersection")
    FrustumIntersection endoverhaul$intersection();

    @Accessor("camX")
    double endoverhaul$camX();

    @Accessor("camY")
    double endoverhaul$camY();

    @Accessor("camZ")
    double endoverhaul$camZ();
}
