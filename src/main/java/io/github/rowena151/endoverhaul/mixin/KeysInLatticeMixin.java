package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.LatticeClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keys that do nothing in a ride through the Lattice are kept from the game here, since the event mods read keys from can't be
 * cancelled ({@link LatticeClient#dropsKey}). First of all (its priority), before what mods add here themselves.
 */
@Mixin(value = KeyboardHandler.class, priority = 100)
public abstract class KeysInLatticeMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$onlyTheSky(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        if (window == minecraft.getWindow().getWindow() && LatticeClient.dropsKey(key, scanCode, action)) ci.cancel();
    }
}
