package io.github.rowena151.endoverhaul.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long a phantom still circles before its next swoop, so a Wyrm's shadow comes back sooner in a fight with another creature. */
@Mixin(targets = "net.minecraft.world.entity.monster.Phantom$PhantomAttackStrategyGoal")
public interface PhantomSweepAccessor {
    @Accessor("nextSweepTick")
    int endoverhaul$nextSweep();

    @Accessor("nextSweepTick")
    void endoverhaul$nextSweep(int ticks);
}
