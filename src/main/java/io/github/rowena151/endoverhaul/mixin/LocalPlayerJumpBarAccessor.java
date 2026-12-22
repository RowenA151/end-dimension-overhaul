package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The horse jump bar's fill, so a ridden Vaulter's own charge can be shown on it (client/RidingClient). */
@Mixin(LocalPlayer.class)
public interface LocalPlayerJumpBarAccessor {
    @Accessor("jumpRidingScale")
    void endoverhaul$setJumpRidingScale(float scale);
}
