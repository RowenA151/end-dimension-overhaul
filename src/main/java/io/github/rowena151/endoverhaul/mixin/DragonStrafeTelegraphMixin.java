package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonStrafePlayerPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A cluster dragon telegraphs its fireballs: it holds its line on the player for {@code dragon.strafeAim} ticks
 * (vanilla 5) while breath gathers at its jaws, and plays its spit when it fires.
 */
@Mixin(DragonStrafePlayerPhase.class)
public abstract class DragonStrafeTelegraphMixin extends AbstractDragonPhaseInstance {
    @Shadow
    private int fireballCharge;

    private DragonStrafeTelegraphMixin(EnderDragon dragon) {
        super(dragon);
    }

    /** {@code fireballCharge >= 5}: the only int 5 in the method. */
    @ModifyConstant(method = "doServerTick", constant = @Constant(intValue = 5), require = 1, allow = 1)
    private int endoverhaul$aim(int vanilla) {
        return dragon instanceof ClusterDragon ? EndOverhaulConfig.dragonStrafeAim() : vanilla;
    }

    @Inject(method = "doServerTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", shift = At.Shift.AFTER))
    private void endoverhaul$spit(CallbackInfo ci) {
        if (dragon instanceof ClusterDragon c) c.playAction("spit");
    }

    /** The charge at the start of this tick: only a rising charge (holding the line) shows and sounds. */
    private int endoverhaul$chargeBefore;

    @Inject(method = "doServerTick", at = @At("HEAD"))
    private void endoverhaul$before(CallbackInfo ci) {
        endoverhaul$chargeBefore = fireballCharge;
    }

    @Inject(method = "doServerTick", at = @At("TAIL"))
    private void endoverhaul$gather(CallbackInfo ci) {
        if (dragon instanceof ClusterDragon c && fireballCharge > endoverhaul$chargeBefore) c.aimingFireball(fireballCharge, endoverhaul$chargeBefore == 0);
    }

    /** The spit is its own sound, not vanilla's level event 1017. */
    @WrapOperation(method = "doServerTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;levelEvent(Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;I)V"))
    private void endoverhaul$spitSound(Level level, Player except, int event, BlockPos pos, int data, Operation<Void> original) {
        if (dragon instanceof ClusterDragon) dragon.playSound(ModSounds.CLUSTER_DRAGON_SHOOT.get(), 10.0F, 0.9F + dragon.getRandom().nextFloat() * 0.2F);
        else original.call(level, except, event, pos, data);
    }
}
