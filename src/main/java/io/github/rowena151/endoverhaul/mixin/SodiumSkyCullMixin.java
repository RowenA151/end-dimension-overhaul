package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.Starveil;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Starveil under Sodium (docs/22): its culling leaves out the End's sky sections for an eye under the veil, as {@link
 * LevelRendererSkyCullMixin} does for vanilla's renderer. Sodium is not compiled against: with none, or one that culls some
 * other way, this does nothing, and the closed-in fog hides the sky ({@code Starveil.fallbackFog}).
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.occlusion.OcclusionCuller", remap = false)
public abstract class SodiumSkyCullMixin {
    /** The section's {@code getOriginY}, taking a plain Object; null when this Sodium has none. */
    @Unique private static final MethodHandle endoverhaul$originY = endoverhaul$find();

    @Unique
    private static MethodHandle endoverhaul$find() {
        try {
            Class<?> section = Class.forName("net.caffeinemc.mods.sodium.client.render.chunk.RenderSection", false, SodiumSkyCullMixin.class.getClassLoader());
            return MethodHandles.publicLookup().findVirtual(section, "getOriginY", MethodType.methodType(int.class)).asType(MethodType.methodType(int.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    @Inject(method = "isSectionVisible(Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSection;Lnet/caffeinemc/mods/sodium/client/render/viewport/Viewport;F)Z", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void endoverhaul$cullSky(@Coerce Object section, @Coerce Object viewport, float distance, CallbackInfoReturnable<Boolean> ci) {
        if (endoverhaul$originY == null) return;
        int y;
        try {
            y = (int) endoverhaul$originY.invokeExact(section);
        } catch (Throwable e) {
            return;
        }
        if (Starveil.sodiumHides(y)) ci.setReturnValue(false);
    }
}
