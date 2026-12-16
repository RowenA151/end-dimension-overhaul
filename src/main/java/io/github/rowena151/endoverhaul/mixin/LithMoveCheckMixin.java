package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.lith.LithCarry;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The server's check that a player's move didn't run into anything new ignores Lith parts: the server's Lith is a
 * tick or two ahead of the one the player's client stood on, and on a climbing lane its back would look like a new
 * collision and rubber-band the player.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class LithMoveCheckMixin {
    @Inject(method = "isPlayerCollidingWithAnythingNew", at = @At("HEAD"))
    private void endoverhaul$ignoreLithParts(net.minecraft.world.level.LevelReader level, net.minecraft.world.phys.AABB box, double x, double y, double z,
            CallbackInfoReturnable<Boolean> cir) {
        LithCarry.ignoreParts(true);
    }

    @Inject(method = "isPlayerCollidingWithAnythingNew", at = @At("RETURN"))
    private void endoverhaul$restoreLithParts(net.minecraft.world.level.LevelReader level, net.minecraft.world.phys.AABB box, double x, double y, double z,
            CallbackInfoReturnable<Boolean> cir) {
        LithCarry.ignoreParts(false);
    }
}
