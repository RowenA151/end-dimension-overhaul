package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The level's entity manager, so the smoke test (which runs before the server ticks) can finish loading entity sections. */
@Mixin(ServerLevel.class)
public interface ServerLevelEntitiesAccessor {
    @Accessor("entityManager")
    PersistentEntitySectionManager<Entity> endoverhaul$entityManager();
}
