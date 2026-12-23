package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** One payload: a player in Upfall armor jumped in the air. Their client moves them; the server counts the jumps and breaks the fall. */
public final class EnhanceNet {
    private EnhanceNet() {}

    public record AirJump() implements CustomPacketPayload {
        public static final Type<AirJump> TYPE = new Type<>(EndOverhaul.id("air_jump"));
        public static final AirJump INSTANCE = new AirJump();
        public static final StreamCodec<FriendlyByteBuf, AirJump> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToServer(AirJump.TYPE, AirJump.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer p) WornEffects.airJump(p);
                })));
    }
}
