package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long an arrow has been stuck in the ground. */
@Mixin(AbstractArrow.class)
public interface ArrowGroundAccessor {
    @Accessor("inGroundTime")
    int endoverhaul$inGroundTime();
}
