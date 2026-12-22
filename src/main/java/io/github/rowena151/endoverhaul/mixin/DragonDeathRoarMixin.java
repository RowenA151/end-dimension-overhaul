package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla's dying dragon roars to every player in every dimension (global level event 1028): right for one dragon,
 * wrong for one per cluster. A cluster dragon's death roar carries only across its own domain. A wild dragon also
 * drops none of vanilla's death XP: its nest's {@code wildDragons.xp} is all it gives.
 */
@Mixin(EnderDragon.class)
public abstract class DragonDeathRoarMixin {
    @WrapOperation(method = "tickDeath", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;globalLevelEvent(ILnet/minecraft/core/BlockPos;I)V"))
    private void endoverhaul$localRoar(Level level, int event, BlockPos pos, int data, Operation<Void> original) {
        if (!((Object) this instanceof ClusterDragon d)) {
            original.call(level, event, pos, data);
            return;
        }
        // Sound range is 16 blocks per unit of volume.
        float volume = (float) (EndOverhaulConfig.dragonRoarRange() / 16.0);
        level.playSound(null, pos, io.github.rowena151.endoverhaul.sound.DragonVoice.of(d, io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_DEATH.get()), SoundSource.HOSTILE, volume, 1.0F);
    }

    @WrapOperation(method = "tickDeath", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
    private void endoverhaul$noWildXp(ServerLevel level, Vec3 pos, int amount, Operation<Void> original) {
        if ((Object) this instanceof ClusterDragon d && d.isWild()) return;
        original.call(level, pos, amount);
    }
}
