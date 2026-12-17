package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Sends each player the placed Dragon Hearts in their dimension ({@link HeartRegistry}, the nearest
 * {@code heartClouds.maxHearts}), so the client can gather breath clouds round them ({@link HeartClouds}). Checked once
 * a second; sent only when a player's list changes (a Heart placed or lifted, a change of dimension).
 */
public final class HeartSync {
    private HeartSync() {}

    /** The Hearts of one dimension, as packed block positions. */
    public record Hearts(String dimension, long[] positions) implements CustomPacketPayload {
        public static final Hearts EMPTY = new Hearts("", new long[0]);
        public static final Type<Hearts> TYPE = new Type<>(EndOverhaul.id("heart_clouds"));
        public static final StreamCodec<FriendlyByteBuf, Hearts> STREAM_CODEC = StreamCodec.of((buf, h) -> {
            buf.writeUtf(h.dimension());
            buf.writeLongArray(h.positions());
        }, buf -> new Hearts(buf.readUtf(), buf.readLongArray()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public List<BlockPos> list() {
            List<BlockPos> out = new ArrayList<>(positions.length);
            for (long p : positions) out.add(BlockPos.of(p));
            return out;
        }
    }

    /** On the client: the Hearts of the dimension the player is in (plain data, no client classes; BreathSky empties it on log out). */
    public static volatile Hearts clientHearts = Hearts.EMPTY;

    private static final Map<UUID, Hearts> SENT = new HashMap<>();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Hearts.TYPE, Hearts.STREAM_CODEC, (payload, ctx) -> clientHearts = payload));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 20 == 7) tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> SENT.clear());
    }

    /**
     * The cloud sources the server would send a player at {@code near} in {@code level}: its placed Hearts, nearest
     * first, at most {@code heartClouds.maxHearts} (none when Heart clouds are off).
     */
    public static List<BlockPos> sources(ServerLevel level, BlockPos near) {
        if (!EndOverhaulConfig.heartClouds()) return List.of();
        List<BlockPos> all = HeartRegistry.get(level.getServer()).in(level.dimension().location().toString());
        all.sort(Comparator.comparingDouble(p -> p.distSqr(near)));
        int max = EndOverhaulConfig.heartCloudMax();
        return all.size() > max ? List.copyOf(all.subList(0, max)) : all;
    }

    /** What player {@code p} should hold now. */
    public static Hearts payload(ServerPlayer p) {
        List<BlockPos> s = sources(p.serverLevel(), p.blockPosition());
        long[] packed = new long[s.size()];
        for (int i = 0; i < packed.length; i++) packed[i] = s.get(i).asLong();
        java.util.Arrays.sort(packed); // the order nearest-first changes as a player walks; the set is what counts
        return new Hearts(p.level().dimension().location().toString(), packed);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.connection == null || !p.connection.hasChannel(Hearts.TYPE)) continue;
            Hearts now = payload(p), last = SENT.get(p.getUUID());
            if (last != null && last.dimension().equals(now.dimension()) && java.util.Arrays.equals(last.positions(), now.positions())) continue;
            SENT.put(p.getUUID(), now);
            PacketDistributor.sendToPlayer(p, now);
        }
    }
}
