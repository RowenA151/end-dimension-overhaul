package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The mist of a breath storm (docs/05): when a dragon dies, its storm falls onto the Eyrie, and with the clouds of breath a low
 * violet mist lies round the perch, a few blocks deep (deeper for an older domain). It gathers in moments and thins out over
 * about a minute, long before the clouds are gone; the sky over it stays clear (Rowen, 2026-12-28: as a thick fog it hid the
 * storm breaking open). The client draws it (client/StormMist), only from the storms this sends: when one falls, and to anyone
 * who enters the End while one lies.
 */
public final class BreathStormMist {
    private BreathStormMist() {}

    /** A storm's mist on the server: the perch, how far round it lies whole (the clouds' spread), when it began, how long it lasts and how deep it is, blocks. */
    public record Storm(int x, int y, int z, int radius, long start, int duration, float depth) {}

    /** On the client: a storm as received, its start in the client's own game time. Plain data, no client classes. */
    public record ClientStorm(int x, int y, int z, int radius, int band, long start, int duration, int gather, float depth) {
        /** 0..1: how much of the mist is there at game time {@code now}. */
        public float strength(long now) {
            return StormFogCurve.settle(now - start, duration, gather);
        }

        /** 0..1: how much of it reaches this far from the perch. */
        public float edge(double distance) {
            return StormFogCurve.edge(distance, radius, band);
        }
    }

    public static volatile List<ClientStorm> clientStorms = List.of();

    /** The storms whose mist lies, by dimension (the storm is the End's, but nothing here assumes there is only one End). */
    private static final java.util.Map<net.minecraft.resources.ResourceKey<Level>, List<Storm>> ACTIVE = new java.util.HashMap<>();

    private static List<Storm> in(ServerLevel level) {
        return ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
    }

    public record Mist(int x, int y, int z, int radius, int band, int elapsed, int duration, int gather, float depth) implements CustomPacketPayload {
        public static final Type<Mist> TYPE = new Type<>(EndOverhaul.id("storm_mist"));
        public static final StreamCodec<FriendlyByteBuf, Mist> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeInt(p.x());
            buf.writeInt(p.y());
            buf.writeInt(p.z());
            buf.writeVarInt(p.radius());
            buf.writeVarInt(p.band());
            buf.writeVarInt(p.elapsed());
            buf.writeVarInt(p.duration());
            buf.writeVarInt(p.gather());
            buf.writeFloat(p.depth());
        }, buf -> new Mist(buf.readInt(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readFloat()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The storm at (x, y, z) is over (its clouds are gone, or the dragon rose again): no more mist comes. */
    public record Clear(int x, int y, int z) implements CustomPacketPayload {
        public static final Type<Clear> TYPE = new Type<>(EndOverhaul.id("storm_mist_clear"));
        public static final StreamCodec<FriendlyByteBuf, Clear> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeInt(p.x());
            buf.writeInt(p.y());
            buf.writeInt(p.z());
        }, buf -> new Clear(buf.readInt(), buf.readInt(), buf.readInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("2").optional()
                .playToClient(Mist.TYPE, Mist.STREAM_CODEC, (p, ctx) -> receive(p, ctx.player().level().getGameTime()))
                .playToClient(Clear.TYPE, Clear.STREAM_CODEC, (p, ctx) -> receive(p)));
        // once a second: a storm whose clouds are all gone (bottled, or blown away) takes its mist with it
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.getGameTime() % 20 == 0 && ACTIVE.containsKey(level.dimension())) checkClouds(level);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getTo() == Level.END && e.getEntity() instanceof ServerPlayer p) resend(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.level().dimension() == Level.END) resend(p);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> ACTIVE.clear());
    }

    /** Client: a storm is over: no more mist comes, and what lies there thins out by itself. */
    static void receive(Clear p) {
        clientStorms = clientStorms.stream().filter(s -> !(s.x() == p.x() && s.y() == p.y() && s.z() == p.z())).toList();
    }

    /** Client: keeps a received storm (replacing an earlier copy of the same one) and drops the ones that are over. */
    static void receive(Mist p, long now) {
        List<ClientStorm> kept = new ArrayList<>();
        for (ClientStorm s : clientStorms)
            if (now - s.start() < s.duration() && !(s.x() == p.x() && s.y() == p.y() && s.z() == p.z())) kept.add(s);
        kept.add(new ClientStorm(p.x(), p.y(), p.z(), p.radius(), p.band(), now - p.elapsed(), p.duration(), p.gather(), p.depth()));
        clientStorms = List.copyOf(kept);
    }

    /**
     * The storm of a dragon that died over {@code center}, its domain {@code days} old: its mist is sent to everyone in
     * the End. Null when the mist is turned off.
     */
    public static Storm begin(ServerLevel end, BlockPos center, int days) {
        if (!EndOverhaulConfig.breathStormMist()) return null;
        float depth = StormFogCurve.depth(EndOverhaulConfig.breathStormMistDepth(), EndOverhaulConfig.breathStormMistPerDay(), EndOverhaulConfig.breathStormMistMax(), days);
        Storm s = new Storm(center.getX(), center.getY(), center.getZ(), EndOverhaulConfig.breathStormSpread(), end.getGameTime(),
                Math.min(EndOverhaulConfig.breathStormMistTicks(), EndOverhaulConfig.breathStormDuration()), depth);
        active(end);
        in(end).removeIf(o -> o.x() == s.x() && o.y() == s.y() && o.z() == s.z());
        in(end).add(s);
        for (ServerPlayer p : end.players()) send(p, s, end.getGameTime());
        return s;
    }

    /** The storms whose mist still lies. */
    public static List<Storm> active(ServerLevel end) {
        long now = end.getGameTime();
        List<Storm> here = in(end);
        here.removeIf(s -> now - s.start() >= s.duration() || now < s.start());
        return List.copyOf(here);
    }

    /**
     * Ends the storm over {@code center} (within 4 blocks; its clouds are gone, or its dragon rose again): it is
     * forgotten and everyone in the level is told so. False if there was none.
     */
    public static boolean end(ServerLevel end, BlockPos center) {
        List<Storm> here = ACTIVE.get(end.dimension());
        if (here == null) return false;
        List<Storm> over = here.stream().filter(s -> Math.abs(s.x() - center.getX()) <= 4 && Math.abs(s.z() - center.getZ()) <= 4).toList();
        here.removeAll(over);
        for (Storm s : over) {
            Clear c = new Clear(s.x(), s.y(), s.z());
            for (ServerPlayer p : end.players())
                if (p.connection != null && p.connection.hasChannel(Clear.TYPE)) PacketDistributor.sendToPlayer(p, c);
        }
        return !over.isEmpty();
    }

    /** Ends each storm in {@code level} whose clouds are all gone; a storm whose centre is not loaded is left alone. */
    public static void checkClouds(ServerLevel level) {
        int spread = EndOverhaulConfig.breathStormSpread();
        for (Storm s : active(level)) {
            BlockPos c = new BlockPos(s.x(), s.y(), s.z());
            if (!level.hasChunk(s.x() >> 4, s.z() >> 4) || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(c))) continue;
            if (Breath.stormClouds(level, c, spread + 3) == 0) end(level, c);
        }
    }

    private static void resend(ServerPlayer p) {
        if (p.level() instanceof ServerLevel end) for (Storm s : active(end)) send(p, s, end.getGameTime());
    }

    private static void send(ServerPlayer p, Storm s, long now) {
        if (p.connection == null || !p.connection.hasChannel(Mist.TYPE)) return; // a test player, or a client without the mod
        PacketDistributor.sendToPlayer(p, new Mist(s.x(), s.y(), s.z(), s.radius(), EndOverhaulConfig.breathStormMistBand(), (int) (now - s.start()),
                s.duration(), EndOverhaulConfig.breathStormMistGather(), s.depth()));
    }
}
