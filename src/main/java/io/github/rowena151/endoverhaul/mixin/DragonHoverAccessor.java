package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoverPhase;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A Cluster Dragon winding up a charge rears up off its perch: its hover target is lifted straight above it. */
@Mixin(DragonHoverPhase.class)
public interface DragonHoverAccessor {
    @Accessor("targetLocation")
    void endoverhaul$setTargetLocation(Vec3 at);
}
