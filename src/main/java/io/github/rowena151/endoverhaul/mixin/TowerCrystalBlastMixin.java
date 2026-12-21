package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.config.CrystalTowerConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A crystal tower's own crystal (the fight's, which shows its base) is climbed to and broken up close, so it blows at
 * {@code crystalTowers.towerCrystalBlast} rather than vanilla's 6, and spares the tower's blocks unless
 * {@code towerCrystalBlastBreaksBlocks}. A crystal a player set down (base hidden) keeps vanilla's blast.
 */
@Mixin(EndCrystal.class)
public abstract class TowerCrystalBlastMixin {
    @Redirect(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"))
    private net.minecraft.world.level.Explosion endoverhaul$towerBlast(Level level, Entity source, DamageSource damage, ExplosionDamageCalculator calc,
            double x, double y, double z, float power, boolean fire, Level.ExplosionInteraction interaction) {
        if (((EndCrystal) (Object) this).showsBottom()) {
            power = (float) CrystalTowerConfig.towerCrystalBlast();
            if (!CrystalTowerConfig.towerCrystalBlastBreaksBlocks()) interaction = Level.ExplosionInteraction.NONE;
        }
        return level.explode(source, damage, calc, x, y, z, power, fire, interaction);
    }
}
