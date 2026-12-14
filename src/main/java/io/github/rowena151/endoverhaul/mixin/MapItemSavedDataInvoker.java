package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Builds map data at an exact center: vanilla's createFresh snaps the center to the map grid. */
@Mixin(MapItemSavedData.class)
public interface MapItemSavedDataInvoker {
    @Invoker("<init>")
    static MapItemSavedData endoverhaul$create(int x, int z, byte scale, boolean trackingPosition, boolean unlimitedTracking,
            boolean locked, ResourceKey<Level> dimension) {
        throw new AssertionError();
    }
}
