package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingScanningPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A resting Cluster Dragon holds vanilla's scan at its start, so it never takes off from an empty Eyrie. */
@Mixin(DragonSittingScanningPhase.class)
public interface SittingScanningAccessor {
    @Accessor("scanningTime")
    void endoverhaul$setScanningTime(int ticks);
}
