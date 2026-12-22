package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The "floating too long" count, reset for a player standing on a Lith (its back is no block), or lifted by something of ours. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerAccessor {
    @Accessor("aboveGroundTickCount")
    void endoverhaul$setAboveGroundTickCount(int ticks);

    /** The same count for a ridden mount (an Upfall field lifts it). */
    @Accessor("aboveGroundVehicleTickCount")
    void endoverhaul$setAboveGroundVehicleTickCount(int ticks);
}
