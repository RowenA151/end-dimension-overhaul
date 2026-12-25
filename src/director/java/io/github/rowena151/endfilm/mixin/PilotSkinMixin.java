package io.github.rowena151.endfilm.mixin;

import io.github.rowena151.endfilm.Pilot;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game's own player looks like the traveler while it flies a shot. */
@Mixin(AbstractClientPlayer.class)
public class PilotSkinMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void endfilm$pilot(CallbackInfoReturnable<PlayerSkin> ci) {
        PlayerSkin skin = Pilot.skin(this);
        if (skin != null) ci.setReturnValue(skin);
    }
}
