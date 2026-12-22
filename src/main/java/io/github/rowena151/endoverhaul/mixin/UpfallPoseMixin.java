package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Upfall (gravity/Upfall): a head-down player stands, crouches and lies with the ceiling as the floor, so room for a pose is looked for below. */
@Mixin(Player.class)
public abstract class UpfallPoseMixin {
    @ModifyExpressionValue(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;position()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 endoverhaul$roomBelow(Vec3 at, @Local(argsOnly = true) Pose pose) {
        Player self = (Player) (Object) this;
        // the server's own tick lets the player rise into the room its client just made, then puts it back: ask where the client is
        if (self instanceof ServerPlayer && !self.isPassenger() && Upfall.headDown(self)) return new Vec3(self.xo, self.yo, self.zo);
        return !self.isLocalPlayer() ? at : at.subtract(0, Upfall.sink(self, self.getDimensions(pose).height()), 0);
    }
}
