package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonStrafePlayerPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A cluster dragon telegraphs its fireballs: it holds its line on the player for {@code dragon.strafeAim} ticks
 * (vanilla 5) while breath gathers at its jaws, and plays its spit when it fires. It also flies at its target to line
 * up: vanilla's flies on round its ring, and fires only if that happens to face the player.
 */
@Mixin(DragonStrafePlayerPhase.class)
public abstract class DragonStrafeTelegraphMixin extends AbstractDragonPhaseInstance {
    @Shadow
    private int fireballCharge;

    @Shadow
    @Nullable
    private Path currentPath;
    @Shadow
    @Nullable
    private Vec3 targetLocation;
    @Shadow
    @Nullable
    private LivingEntity attackTarget;

    /** It turns out once this near its target (blocks across), and comes in again from this far. */
    private static final double TURN_OUT = 18, TURN_IN = 44;
    /** Flying out to come round again. */
    private boolean endoverhaul$out;
    /** Ticks left of a climb over what holds it. */
    private int endoverhaul$climb;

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
        if (!(dragon instanceof ClusterDragon c) || attackTarget == null) return;
        currentPath = null;
        double dist = Math.hypot(attackTarget.getX() - dragon.getX(), attackTarget.getZ() - dragon.getZ());
        if (endoverhaul$out && dist > TURN_IN) endoverhaul$out = false;
        else if (!endoverhaul$out && dist < TURN_OUT) {
            endoverhaul$out = true;
            Vec3 v = dragon.getDeltaMovement().multiply(1, 0, 1);
            if (v.lengthSqr() < 1.0E-3) v = new Vec3(dragon.getX() - attackTarget.getX() + 0.01, 0, dragon.getZ() - attackTarget.getZ());
            targetLocation = dragon.position().add(v.normalize().scale(80)).with(Direction.Axis.Y, attackTarget.getY() + 24);
        }
        if (!endoverhaul$out) targetLocation = attackTarget.position().add(0, 14, 0);
        if (endoverhaul$climb > 0) endoverhaul$climb--;
        else if (c.stuckTicks() > 6) endoverhaul$climb = 15; // held by a tower or a cliff: up over it
        if (endoverhaul$climb > 0) targetLocation = dragon.position().add(0, 30, 0);
    }

    @Inject(method = "begin", at = @At("TAIL"))
    private void endoverhaul$begin(CallbackInfo ci) {
        endoverhaul$out = false;
        endoverhaul$climb = 0;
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
