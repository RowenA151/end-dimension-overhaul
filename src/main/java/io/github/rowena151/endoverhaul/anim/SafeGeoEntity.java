package io.github.rowena151.endoverhaul.anim;

import javax.annotation.Nullable;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.network.packet.EntityAnimTriggerPacket;
import software.bernie.geckolib.network.packet.StopTriggeredEntityAnimPacket;

/**
 * The mod's GeckoLib creatures implement this instead of {@link GeoEntity}. Server side, GeckoLib's own
 * {@code triggerAnim}/{@code stopTriggeredAnim} send their payload to every player tracking the entity, and NeoForge
 * throws (out of the entity's tick) for a player whose connection never registered GeckoLib's channels: a client
 * without GeckoLib, or a game test's mock player standing near the creature. Here the same packets go only to the
 * watchers that can take them; the client side is unchanged.
 */
public interface SafeGeoEntity extends GeoEntity {
    @Override
    default void triggerAnim(@Nullable String controllerName, String animName) {
        Entity self = (Entity) this;
        if (self.level().isClientSide) {
            GeoEntity.super.triggerAnim(controllerName, animName);
            return;
        }
        sendToWatchers(self, new EntityAnimTriggerPacket(self.getId(), false, controllerName == null ? "" : controllerName, animName));
    }

    @Override
    default void stopTriggeredAnim(@Nullable String controllerName, @Nullable String animName) {
        Entity self = (Entity) this;
        if (self.level().isClientSide) {
            GeoEntity.super.stopTriggeredAnim(controllerName, animName);
            return;
        }
        sendToWatchers(self, new StopTriggeredEntityAnimPacket(self.getId(), false,
                controllerName == null ? "" : controllerName, animName == null ? "" : animName));
    }

    /** Sends to the players tracking {@code entity} (and itself, if a player) whose connection has the payload's channel. */
    static void sendToWatchers(Entity entity, CustomPacketPayload payload) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        for (ServerPlayer p : level.getChunkSource().chunkMap.getPlayersWatching(entity)) sendIfListening(p, payload);
        if (entity instanceof ServerPlayer self) sendIfListening(self, payload);
    }

    private static void sendIfListening(ServerPlayer p, CustomPacketPayload payload) {
        if (p.connection != null && p.connection.hasChannel(payload)) PacketDistributor.sendToPlayer(p, payload);
    }
}
