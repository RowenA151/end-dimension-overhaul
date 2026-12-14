package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Tells a client whether its player is inside an active domain, so it can draw the breath cloud layer. Only the flag
 * crosses the wire; the client works out the tide height from its own day time.
 */
public final class DomainSync {
    private DomainSync() {}

    /** On the client: whether the local player is in an active domain. Plain data, no client classes. */
    public static volatile boolean clientInDomain;
    /** On the client: the server's cloud mean and tide amplitude, so the layer is drawn where grounding stops. */
    public static volatile int clientCloudMean = 160, clientTideAmplitude = 16;

    public record InDomain(boolean active, int cloudMean, int tideAmplitude) implements CustomPacketPayload {
        public static final Type<InDomain> TYPE = new Type<>(EndOverhaul.id("in_domain"));
        public static final StreamCodec<FriendlyByteBuf, InDomain> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, InDomain::active, ByteBufCodecs.VAR_INT, InDomain::cloudMean, ByteBufCodecs.VAR_INT, InDomain::tideAmplitude,
                InDomain::new);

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
                }));
    }

    public static void send(ServerPlayer p, boolean active) {
        if (p.connection == null || !p.connection.hasChannel(InDomain.TYPE)) return; // a test player, or a client without the mod
        PacketDistributor.sendToPlayer(p, new InDomain(active, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cloudMean(),
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.tideAmplitude()));
    }
}
