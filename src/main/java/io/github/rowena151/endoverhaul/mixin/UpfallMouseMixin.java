package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.UpfallClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Upfall (client/UpfallClient): with the view rolled over, the mouse turns the way the picture moves. */
@Mixin(MouseHandler.class)
public abstract class UpfallMouseMixin {
    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
    private double endoverhaul$yaw(double yaw) {
        return UpfallClient.viewRolled() ? -yaw : yaw;
    }

    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
    private double endoverhaul$pitch(double pitch) {
        return UpfallClient.viewRolled() ? -pitch : pitch;
    }
}
