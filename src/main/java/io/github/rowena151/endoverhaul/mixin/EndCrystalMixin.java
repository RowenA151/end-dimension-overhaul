package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A crystal that breaks while healing a cluster dragon hurts it, as vanilla's fight does for its one dragon. */
@Mixin(EndCrystal.class)
public abstract class EndCrystalMixin {
    @Inject(method = "onDestroyedBy", at = @At("HEAD"))
    private void endoverhaul$hurtClusterDragon(DamageSource source, CallbackInfo ci) {
        EndCrystal self = (EndCrystal) (Object) this;
        if (self.level().isClientSide) return;
        for (ClusterDragon d : self.level().getEntitiesOfClass(ClusterDragon.class, self.getBoundingBox().inflate(128)))
            d.onCrystalDestroyed(self, self.blockPosition(), source);
        // a crystal tower that lost its crystal becomes a Chain Anchor (change plan Dec 21, dragon track)
        if (self.level() instanceof net.minecraft.server.level.ServerLevel server) io.github.rowena151.endoverhaul.chain.ChainWard.anchorTower(server, self);
    }
}
