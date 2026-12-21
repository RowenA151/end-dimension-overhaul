package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonDeathPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingApproachPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonTakeoffPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Vanilla's phases find the perch by the heightmap over the fight origin, so a Dragon Heart standing on the pedestal
 * would become the perch. A cluster dragon's origin already holds the place on its nest's bedrock socket: land, take off and die
 * there, whatever stands on it. A vanilla dragon keeps the heightmap.
 */
@Mixin({DragonHoldingPatternPhase.class, DragonLandingApproachPhase.class, DragonLandingPhase.class, DragonTakeoffPhase.class, DragonDeathPhase.class})
public abstract class DragonPerchHeightMixin extends AbstractDragonPhaseInstance {
    private DragonPerchHeightMixin(EnderDragon dragon) {
        super(dragon);
    }

    @Redirect(method = {"findNewTarget", "doServerTick"}, require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getHeightmapPos(Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"))
    private BlockPos endoverhaul$perchHeight(Level level, Heightmap.Types type, BlockPos pos) {
        if (dragon instanceof ClusterDragon) {
            BlockPos o = dragon.getFightOrigin();
            if (o.getX() == pos.getX() && o.getZ() == pos.getZ() && o.getY() > level.getMinBuildHeight()) return o;
        }
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.heightmapPos(level, type, pos);
    }
}
