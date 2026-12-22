package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.rowena151.endoverhaul.client.EndLight;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The End's blocks have a lit side and a dark one ({@link EndLight}). */
@Mixin(ClientLevel.class)
public abstract class ClientLevelShadeMixin {
    @ModifyReturnValue(method = "getShade(Lnet/minecraft/core/Direction;Z)F", at = @At("RETURN"))
    private float endoverhaul$face(float vanilla, Direction face, boolean shade) {
        return shade && EndLight.shades((ClientLevel) (Object) this) ? EndLight.shade(face, vanilla) : vanilla;
    }

    @ModifyReturnValue(method = "getShade(FFFZ)F", at = @At("RETURN"), remap = false)
    private float endoverhaul$slant(float vanilla, float x, float y, float z, boolean shade) {
        return shade && EndLight.shades((ClientLevel) (Object) this) ? EndLight.shade(x, y, z, vanilla) : vanilla;
    }
}
