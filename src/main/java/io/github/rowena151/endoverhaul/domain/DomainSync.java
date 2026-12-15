package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Tells a client whether its player is inside an active domain, and where the nearest living domain's breath layer
 * hangs (centre and radius in End blocks), so it can draw the layer from below or from outside. The client works out
 * the tide height from its own day time.
 */
public final class DomainSync {
    private DomainSync() {}

    /** On the client: whether the local player is in an active domain. Plain data, no client classes. */
    public static volatile boolean clientInDomain;
    /** On the client: the server's cloud mean and tide amplitude, so the layer is drawn where grounding stops. */
    public static volatile int clientCloudMean = 160, clientTideAmplitude = 16;
    /** On the client: the breath layer in view (centre x, z and radius in End blocks; radius 0 when none is near). */
    public static volatile int clientLayerX, clientLayerZ, clientLayerRadius;

    public record InDomain(boolean active, int cloudMean, int tideAmplitude, int layerX, int layerZ, int layerRadius) implements CustomPacketPayload {
        public static final Type<InDomain> TYPE = new Type<>(EndOverhaul.id("in_domain"));
        public static final StreamCodec<FriendlyByteBuf, InDomain> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBoolean(p.active());
            buf.writeVarInt(p.cloudMean());
            buf.writeVarInt(p.tideAmplitude());
            buf.writeInt(p.layerX());
            buf.writeInt(p.layerZ());
            buf.writeVarInt(p.layerRadius());
        }, buf -> new InDomain(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1")
                .playToClient(InDomain.TYPE, InDomain.STREAM_CODEC, (payload, ctx) -> {
                    clientCloudMean = payload.cloudMean();
                    clientTideAmplitude = payload.tideAmplitude();
                    clientInDomain = payload.active();
                    clientLayerX = payload.layerX();
                    clientLayerZ = payload.layerZ();
                    clientLayerRadius = payload.layerRadius();
                }));
    }

    /** {@code layer}: {x, z, radius} of the living domain whose breath layer is in view, or null. */
    public static void send(ServerPlayer p, boolean active, @javax.annotation.Nullable int[] layer) {
        if (p.connection == null || !p.connection.hasChannel(InDomain.TYPE)) return; // a test player, or a client without the mod
        PacketDistributor.sendToPlayer(p, new InDomain(active, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cloudMean(),
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.tideAmplitude(), layer == null ? 0 : layer[0], layer == null ? 0 : layer[1],
                layer == null ? 0 : layer[2]));
    }
}
