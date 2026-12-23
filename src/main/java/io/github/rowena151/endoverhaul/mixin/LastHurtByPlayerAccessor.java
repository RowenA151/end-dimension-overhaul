package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long a player's blow still counts: {@code setLastHurtByPlayer} sets it to the mob's age, which for an old one is as good as for ever. */
@Mixin(LivingEntity.class)
public interface LastHurtByPlayerAccessor {
    @Accessor("lastHurtByPlayerTime")
    void endoverhaul$setLastHurtByPlayerTime(int ticks);
}
