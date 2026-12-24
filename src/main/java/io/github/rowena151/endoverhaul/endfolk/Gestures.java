package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Shulker;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * What a vanilla Enderman or Shulker is doing with its body, told to the players who see it: the client lays the pose over
 * whatever its model is doing ({@code client/EndFolkPoses}), vanilla's or a resource pack's.
 */
public final class Gestures {
    private Gestures() {}

    public enum Gesture { NONE, TEAR, LIFT, THROW, BOW, COWER, GIVE, SHIVER, SNAP, THUMP, CRADLE, STROKE }

    /** Server to client: {@code entity} does {@code gesture} for {@code ticks}. */
    public record Play(int entity, int gesture, int ticks) implements CustomPacketPayload {
        public static final Type<Play> TYPE = new Type<>(EndOverhaul.id("end_folk_gesture"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Play> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Play::entity, ByteBufCodecs.VAR_INT, Play::gesture, ByteBufCodecs.VAR_INT, Play::ticks, Play::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** A gesture as the client plays it: since which of the entity's ticks, and for how many. */
    public record Playing(Gesture gesture, int since, int ticks) {
        public float time(int tickCount, float partial) {
            return tickCount - since + partial;
        }
    }

    /** Ticks a wind-up's last pose is held for the blow that follows it to take over from. */
    private static final int HOLD = 4;
    /** Client thread only. */
    private static final Map<Entity, Playing> PLAYING = new WeakHashMap<>();

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Play.TYPE, Play.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                    Entity who = ctx.player().level().getEntity(payload.entity());
                    Gesture[] all = Gesture.values();
                    if (who != null && payload.gesture() >= 0 && payload.gesture() < all.length) begin(who, all[payload.gesture()], payload.ticks());
                })));
    }

    /** Server side: {@code who} does {@code g} for {@code ticks}; {@link Gesture#NONE} ends what it was doing. */
    public static void play(Entity who, Gesture g, int ticks) {
        if (!(who.level() instanceof ServerLevel level)) return;
        Play p = new Play(who.getId(), g.ordinal(), ticks);
        for (ServerPlayer to : level.getChunkSource().chunkMap.getPlayers(who.chunkPosition(), false))
            if (to.connection != null && to.connection.hasChannel(Play.TYPE)) PacketDistributor.sendToPlayer(to, p);
    }

    /** Client side: starts it, or goes on with the same looping one. */
    private static void begin(Entity who, Gesture g, int ticks) {
        Playing was = playing(who);
        if (g == Gesture.NONE) {
            PLAYING.remove(who);
            return;
        }
        boolean on = was != null && was.gesture() == g && g == Gesture.COWER;
        PLAYING.put(who, new Playing(g, on ? was.since() : who.tickCount, on ? who.tickCount - was.since() + ticks : ticks));
        if (g == Gesture.SNAP && who instanceof Shulker s) ShulkerKin.slam(s);
    }

    /** Client side: what it is doing now, or null. */
    @Nullable
    public static Playing playing(Entity who) {
        if (PLAYING.isEmpty()) return null;
        Playing p = PLAYING.get(who);
        if (p == null) return null;
        int t = who.tickCount - p.since();
        if (t >= 0 && t < p.ticks() + (p.gesture() == Gesture.TEAR || p.gesture() == Gesture.LIFT ? HOLD : 0)) return p;
        PLAYING.remove(who);
        return null;
    }
}
