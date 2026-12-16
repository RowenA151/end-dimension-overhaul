package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The "floating too long" count, reset for a player standing on a Lith (its back is no block). */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerAccessor {
    @Accessor("aboveGroundTickCount")
    void endoverhaul$setAboveGroundTickCount(int ticks);
}
