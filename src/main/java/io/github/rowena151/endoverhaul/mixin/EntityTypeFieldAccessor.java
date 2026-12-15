package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Sets an entity's type after construction. The vanilla EnderDragon constructor ignores the type it is given and
 * passes {@code EntityType.ENDER_DRAGON} to its super constructor, so a subclass registered under its own type
 * (the Cluster Dragon) would otherwise save, sync and render as a vanilla dragon.
 */
@Mixin(Entity.class)
public interface EntityTypeFieldAccessor {
    @Mutable
    @Accessor("type")
    void endoverhaul$setType(EntityType<?> type);
}
