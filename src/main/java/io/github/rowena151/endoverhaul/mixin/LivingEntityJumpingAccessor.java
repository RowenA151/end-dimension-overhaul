package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Whether a living entity holds jump. A rider's jump key reaches the server in its input packet and sets this flag on
 * both sides, so a Vaulter reads its charge from it without a packet of its own.
 */
@Mixin(LivingEntity.class)
public interface LivingEntityJumpingAccessor {
    @Accessor("jumping")
    boolean endoverhaul$jumping();
}
