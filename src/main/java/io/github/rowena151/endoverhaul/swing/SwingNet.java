package io.github.rowena151.endoverhaul.swing;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The Swingline's one payload: the client says whether its player is climbing (-1), lowering (+1) or holding (0). The
 * server owns the rope (anchor and length, synced on the hook entity); the client only moves its own player on it.
 */
public final class SwingNet {
    private SwingNet() {}

    public record Reel(byte dir) implements CustomPacketPayload {
        public static final Type<Reel> TYPE = new Type<>(EndOverhaul.id("swingline_reel"));
        public static final StreamCodec<FriendlyByteBuf, Reel> STREAM_CODEC = ByteBufCodecs.BYTE.map(Reel::new, Reel::dir).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToServer(Reel.TYPE, Reel.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                    Player p = ctx.player();
                    int dir = Math.max(-1, Math.min(1, payload.dir()));
                    SwingHook hook = SwingHook.latchedOf(p);
                    if (hook != null) hook.setReel(dir);
                })));
    }
}
