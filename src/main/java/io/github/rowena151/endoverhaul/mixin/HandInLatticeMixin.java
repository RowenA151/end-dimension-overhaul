package io.github.rowena151.endoverhaul.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.client.LatticeClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No hands in the Lattice. RenderHandEvent is not enough: Punchy draws its own arms where this begins, whatever the event
 * says, so this goes first (its priority) and with it Iris's hands, which also come through here.
 */
@Mixin(value = ItemInHandRenderer.class, priority = 100)
public abstract class HandInLatticeMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$noHands(float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers, LocalPlayer player, int light, CallbackInfo ci) {
        if (LatticeClient.inLattice()) ci.cancel();
    }
}
