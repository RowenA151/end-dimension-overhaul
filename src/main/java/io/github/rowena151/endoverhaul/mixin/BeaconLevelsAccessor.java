package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How many layers stand under a beacon: the bosses' blocks do more on a whole one (boss/BossBlock). */
@Mixin(BeaconBlockEntity.class)
public interface BeaconLevelsAccessor {
    @Accessor("levels")
    int endoverhaul$levels();
}
