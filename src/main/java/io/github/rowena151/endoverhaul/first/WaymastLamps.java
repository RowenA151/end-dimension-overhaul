package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.structure.FirstWellPiece;
import io.github.rowena151.endoverhaul.worldgen.FirstSites;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The Waymast lamps (Dec 21): each player is told, for the wells within {@code margin.waymastSyncRange}, what their
 * Waymast's lamp shows for them: star-gold with today's asked item floating over it (an ask is open for you), cyan (you
 * answered here today), dark (the well is dry, or its First are gone), or plain (nothing asked). The lamp block itself is
 * one block for everyone; the colour is drawn by the client ({@code client/WaymastLampsClient}). Sent every two seconds,
 * only when it changed. Only loaded wells are read; the lamp's place comes from the well's structure piece.
 */
public final class WaymastLamps {
    private WaymastLamps() {}

    public static final byte PLAIN = 0, OPEN = 1, ANSWERED = 2, DARK = 3;

    /** One lamp: where it hangs, what it shows for this player, and the asked item (air unless OPEN). */
    public record Lamp(BlockPos pos, byte state, Item item) {}

    public record Lamps(List<Lamp> lamps) implements CustomPacketPayload {
        public static final Type<Lamps> TYPE = new Type<>(EndOverhaul.id("waymast_lamps"));
        public static final StreamCodec<FriendlyByteBuf, Lamps> STREAM_CODEC = StreamCodec.of((buf, l) -> {
            buf.writeVarInt(l.lamps().size());
            for (Lamp a : l.lamps()) {
                buf.writeBlockPos(a.pos());
                buf.writeByte(a.state());
                buf.writeVarInt(BuiltInRegistries.ITEM.getId(a.item()));
            }
        }, buf -> {
            int n = Math.min(buf.readVarInt(), 256);
            List<Lamp> out = new ArrayList<>(n);
            for (int i = 0; i < n; i++) out.add(new Lamp(buf.readBlockPos(), buf.readByte(), BuiltInRegistries.ITEM.byId(buf.readVarInt())));
            return new Lamps(out);
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** On the client: the lamps last sent. */
    public static volatile Lamps clientLamps = new Lamps(List.of());

    private static final Map<UUID, List<Lamp>> SENT = new ConcurrentHashMap<>();
    /** Each well's lamp position (by its Heart), from its structure piece; a missing entry is looked up again. */
    private static final Map<Long, BlockPos> LAMP_AT = new ConcurrentHashMap<>();
    private static final BlockPos NO_LAMP = new BlockPos(0, Integer.MIN_VALUE / 2, 0);

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Lamps.TYPE, Lamps.STREAM_CODEC, (payload, ctx) -> clientLamps = payload));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 40 == 0) tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            SENT.clear();
            LAMP_AT.clear();
        });
    }

    private static void tick(MinecraftServer server) {
        if (!MarginConfig.waymast()) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.connection == null || !p.connection.hasChannel(Lamps.TYPE)) continue;
            List<Lamp> now = p.level().dimension() == Level.END ? lamps(p.serverLevel(), p) : List.of();
            List<Lamp> was = SENT.get(p.getUUID());
            if (now.equals(was) || now.isEmpty() && was == null) continue;
            SENT.put(p.getUUID(), now);
            PacketDistributor.sendToPlayer(p, new Lamps(now));
        }
    }

    /** The lamps of the loaded wells within range of {@code p}, as {@code p} sees them. */
    public static List<Lamp> lamps(ServerLevel level, ServerPlayer p) {
        List<Lamp> out = new ArrayList<>();
        var l = EndLattice.forSeed(level.getSeed());
        int range = MarginConfig.waymastSyncRange();
        for (var site : FirstSites.wells(l).near(p.getX(), p.getZ(), range)) {
            if (!level.hasChunk(site.chunkX(), site.chunkZ())) continue;
            LevelChunk chunk = level.getChunk(site.chunkX(), site.chunkZ());
            for (var be : chunk.getBlockEntities().values()) {
                if (!(be instanceof WellHeartBlockEntity heart)) continue;
                BlockPos lamp = lampOf(level, heart.getBlockPos());
                if (lamp == null) continue;
                out.add(state(level, heart, p, lamp));
            }
        }
        return out;
    }

    /** What {@code heart}'s lamp at {@code lamp} shows for {@code p}. */
    public static Lamp state(ServerLevel level, WellHeartBlockEntity heart, ServerPlayer p, BlockPos lamp) {
        if (!heart.full() || heart.population() <= 0) return new Lamp(lamp, DARK, Items.AIR);
        long now = level.getGameTime();
        WellAskOffer.Today t = WellAskOffer.today(level, heart, now);
        if (t == null) return new Lamp(lamp, PLAIN, Items.AIR);
        heart.askDay(t.day());
        if (heart.askAnswered(p.getUUID())) return new Lamp(lamp, ANSWERED, Items.AIR);
        if (WellAskOffer.spent(p, now)) return new Lamp(lamp, PLAIN, Items.AIR);
        return new Lamp(lamp, OPEN, t.item());
    }

    /** The lamp of the well whose Heart is at {@code heart}, from its structure piece; null with none (a border stump, no mast). */
    @Nullable
    public static BlockPos lampOf(ServerLevel level, BlockPos heart) {
        BlockPos got = LAMP_AT.get(heart.asLong());
        if (got != null) return got == NO_LAMP ? null : got;
        BlockPos found = null;
        boolean seen = false;
        for (var start : level.getChunk(heart.getX() >> 4, heart.getZ() >> 4).getAllStarts().values())
            for (var piece : start.getPieces())
                if (piece instanceof FirstWellPiece w && w.heart().equals(heart)) {
                    found = w.lampPos();
                    seen = true;
                }
        if (!seen) return null; // the start is not in this chunk: ask again later
        if (LAMP_AT.size() > 4096) LAMP_AT.clear();
        LAMP_AT.put(heart.asLong(), found == null ? NO_LAMP : found);
        return found;
    }

    /** For tests: forget what was sent and where lamps hang. */
    public static void reset() {
        SENT.clear();
        LAMP_AT.clear();
    }
}
