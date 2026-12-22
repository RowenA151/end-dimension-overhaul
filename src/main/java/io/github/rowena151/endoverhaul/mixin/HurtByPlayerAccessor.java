package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whose kill a death counts as (vanilla's own setter starts the clock at the creature's age, not at the five seconds a hit gives). */
@Mixin(LivingEntity.class)
public interface HurtByPlayerAccessor {
    @Accessor("lastHurtByPlayer")
    void endoverhaul$hurtBy(Player player);

    @Accessor("lastHurtByPlayerTime")
    void endoverhaul$hurtByFor(int ticks);
}
