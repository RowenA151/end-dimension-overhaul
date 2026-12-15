package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A shulker bullet's lock, so a shulker outside a domain can lose it (bestiary sphere 3). */
@Mixin(ShulkerBullet.class)
public interface ShulkerBulletAccessor {
    @Accessor("finalTarget")
    Entity endoverhaul$target();

    @Accessor("finalTarget")
    void endoverhaul$setTarget(Entity target);

    @Accessor("targetId")
    void endoverhaul$setTargetId(java.util.UUID id);
}
