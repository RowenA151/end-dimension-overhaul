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
 * The breath storm's fog (docs/05, "the storm collapses into bottleable fog"): while a dead dragon's breath storm hangs
 * over its Eyrie, players inside it see a thick violet fog that gathers and clears with the storm and thins to nothing
 * {@code kill.breathStormFogBand} blocks past the clouds' spread; older domains collapse into thicker fog. Nowhere else
 * and at no other time: the client draws it only from the storms this sends (on the storm, and to anyone who enters
 * the End while one hangs).
 */
public final class BreathStormFog {
    private BreathStormFog() {}

    /** A storm on the server: centre, radius of full fog (the clouds' spread), when it began, how long, and its far plane. */
    public record Storm(int x, int y, int z, int radius, long start, int duration, int far) {
        /** 0..1: how thick its fog is at (px, py, pz) at game time {@code now}. */
        public float strength(double px, double py, double pz, long now) {
            double dx = px - (x + 0.5), dy = py - y, dz = pz - (z + 0.5);
            return StormFogCurve.life(now - start, duration, EndOverhaulConfig.breathStormFogFade())
                    * StormFogCurve.edge(Math.sqrt(dx * dx + dy * dy + dz * dz), radius, EndOverhaulConfig.breathStormFogBand());
        }
    }

    /** On the client: a storm as received, its start in the client's own game time. Plain data, no client classes. */
    public record ClientStorm(int x, int y, int z, int radius, int band, long start, int duration, int fade, int far) {
        public float strength(double px, double py, double pz, long now) {
            double dx = px - (x + 0.5), dy = py - y, dz = pz - (z + 0.5);
            return StormFogCurve.life(now - start, duration, fade) * StormFogCurve.edge(Math.sqrt(dx * dx + dy * dy + dz * dz), radius, band);
        }
    }

    public static volatile List<ClientStorm> clientStorms = List.of();

    /** The storms whose fog hangs, by dimension (the storm is the End's, but nothing here assumes there is only one End). */
    private static final java.util.Map<net.minecraft.resources.ResourceKey<Level>, List<Storm>> ACTIVE = new java.util.HashMap<>();

    private static List<Storm> in(ServerLevel level) {
        return ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
    }

    public record Fog(int x, int y, int z, int radius, int band, int elapsed, int duration, int fade, int far) implements CustomPacketPayload {
        public static final Type<Fog> TYPE = new Type<>(EndOverhaul.id("storm_fog"));
        public static final StreamCodec<FriendlyByteBuf, Fog> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeInt(p.x());
            buf.writeInt(p.y());
            buf.writeInt(p.z());
            buf.writeVarInt(p.radius());
            buf.writeVarInt(p.band());
            buf.writeVarInt(p.elapsed());
            buf.writeVarInt(p.duration());
            buf.writeVarInt(p.fade());
            buf.writeVarInt(p.far());
        }, buf -> new Fog(buf.readInt(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The storm at (x, y, z) is over (its clouds are gone, or the dragon rose again): its fog clears now. */
    public record Clear(int x, int y, int z) implements CustomPacketPayload {
        public static final Type<Clear> TYPE = new Type<>(EndOverhaul.id("storm_fog_clear"));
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
                .playToClient(Fog.TYPE, Fog.STREAM_CODEC, (p, ctx) -> receive(p, ctx.player().level().getGameTime()))
                .playToClient(Clear.TYPE, Clear.STREAM_CODEC, (p, ctx) -> receive(p, ctx.player().level().getGameTime())));
        // once a second: a storm whose clouds are all gone (bottled, or blown away) takes its fog with it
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

    /** Client: a storm is over; its fog eases out over the fade from where it stands rather than vanishing. */
    static void receive(Clear p, long now) {
        List<ClientStorm> kept = new ArrayList<>();
        for (ClientStorm s : clientStorms) {
            if (now - s.start() >= s.duration()) continue;
            if (s.x() == p.x() && s.y() == p.y() && s.z() == p.z()) {
                long elapsed = Math.max(0, now - s.start());
                if (elapsed + s.fade() < s.duration())
                    kept.add(new ClientStorm(s.x(), s.y(), s.z(), s.radius(), s.band(), s.start(), (int) (elapsed + s.fade()), s.fade(), s.far()));
                else kept.add(s); // already clearing
            } else kept.add(s);
        }
        clientStorms = List.copyOf(kept);
    }

    /** Client: keeps a received storm (replacing an earlier copy of the same one) and drops the ones that are over. */
    static void receive(Fog p, long now) {
        List<ClientStorm> kept = new ArrayList<>();
        for (ClientStorm s : clientStorms)
            if (now - s.start() < s.duration() && !(s.x() == p.x() && s.y() == p.y() && s.z() == p.z())) kept.add(s);
        kept.add(new ClientStorm(p.x(), p.y(), p.z(), p.radius(), p.band(), now - p.elapsed(), p.duration(), p.fade(), p.far()));
        clientStorms = List.copyOf(kept);
    }

    /**
     * The storm of a dragon that died over {@code center}, its domain {@code days} old: its fog is sent to everyone in
     * the End (the client draws it only inside the storm). Null when the fog is turned off.
     */
    public static Storm begin(ServerLevel end, BlockPos center, int days) {
        if (!EndOverhaulConfig.breathStormFog()) return null;
        int far = StormFogCurve.farPlane(EndOverhaulConfig.breathStormFogDistance(), EndOverhaulConfig.breathStormFogPerDay(),
                EndOverhaulConfig.breathStormFogMin(), days);
        Storm s = new Storm(center.getX(), center.getY(), center.getZ(), EndOverhaulConfig.breathStormSpread(), end.getGameTime(),
                EndOverhaulConfig.breathStormDuration(), far);
        active(end);
        in(end).removeIf(o -> o.x() == s.x() && o.y() == s.y() && o.z() == s.z());
        in(end).add(s);
        for (ServerPlayer p : end.players()) send(p, s, end.getGameTime());
        return s;
    }

    /** The storms whose fog still hangs. */
    public static List<Storm> active(ServerLevel end) {
        long now = end.getGameTime();
        List<Storm> here = in(end);
        here.removeIf(s -> now - s.start() >= s.duration() || now < s.start());
        return List.copyOf(here);
    }

    /**
     * Ends the storm over {@code center} (within 4 blocks; its clouds are gone, or its dragon rose again): it is
     * forgotten and everyone in the level is told to clear its fog. False if there was none.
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
        if (p.connection == null || !p.connection.hasChannel(Fog.TYPE)) return; // a test player, or a client without the mod
        PacketDistributor.sendToPlayer(p, new Fog(s.x(), s.y(), s.z(), s.radius(), EndOverhaulConfig.breathStormFogBand(), (int) (now - s.start()),
                s.duration(), EndOverhaulConfig.breathStormFogFade(), s.far()));
    }
}
