package io.github.rowena151.endoverhaul.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What a level's entities are kept in, for {@link io.github.rowena151.endoverhaul.entity.StrandedEntities}. */
@Mixin(PersistentEntitySectionManager.class)
public interface EntityManagerAccessor<T extends EntityAccess> {
    @Accessor("sectionStorage")
    EntitySectionStorage<T> endoverhaul$sections();

    @Accessor("chunkVisibility")
    Long2ObjectMap<Visibility> endoverhaul$visibility();
}
