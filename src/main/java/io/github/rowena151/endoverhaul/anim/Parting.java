package io.github.rowena151.endoverhaul.anim;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * How a creature that is gone from the world in one tick (it blinks away, steps into a well, goes into a bottle) is still
 * seen to go: the server tells who can see it which clip it leaves with, and removes or moves it at once as before; each
 * client plays the clip on a picture of it ({@code client/PartingView}). So nothing in the game waits for the clip.
 */
public final class Parting {
    private Parting() {}

    /** Set by the client. */
    public static Consumer<Leaves> client = p -> {};

    /**
     * {@code entity} leaves with {@code clip} of its {@link Anims#ACTION} controller, seen for {@code ticks}, going by
     * {@code (x, y, z)} from where it stands in the first {@code travel} of them.
     */
    public record Leaves(int entity, String clip, int ticks, int travel, float x, float y, float z) implements CustomPacketPayload {
        public static final Type<Leaves> TYPE = new Type<>(EndOverhaul.id("leaves"));
        public static final StreamCodec<ByteBuf, Leaves> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public Leaves decode(ByteBuf b) {
                return new Leaves(ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b),
                        b.readFloat(), b.readFloat(), b.readFloat());
            }

            @Override
            public void encode(ByteBuf b, Leaves p) {
                ByteBufCodecs.VAR_INT.encode(b, p.entity);
                ByteBufCodecs.STRING_UTF8.encode(b, p.clip);
                ByteBufCodecs.VAR_INT.encode(b, p.ticks);
                ByteBufCodecs.VAR_INT.encode(b, p.travel);
                b.writeFloat(p.x);
                b.writeFloat(p.y);
                b.writeFloat(p.z);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Leaves.TYPE, Leaves.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> client.accept(payload))));
    }

    /** {@code e} is about to go from where it stands: call it just before it is moved or removed. */
    public static void leave(Entity e, String clip, int ticks) {
        leave(e, clip, ticks, e.position(), 0);
    }

    /** The same, and it goes to {@code to} in the first {@code travel} ticks. */
    public static void leave(Entity e, String clip, int ticks, Vec3 to, int travel) {
        if (!(e.level() instanceof ServerLevel)) return;
        Vec3 by = to.subtract(e.position());
        PacketDistributor.sendToPlayersTrackingEntity(e, new Leaves(e.getId(), clip, ticks, travel, (float) by.x, (float) by.y, (float) by.z));
    }
}
