package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The vanilla Compass in the End (2026-12-18): the server tells each player in the End where the nearest Eyrie whose
 * dragon lives is ({@link DragonSense#nearestLivingEyrie}), every {@code egg.eyrieSyncTicks}, only when it changed; the
 * client's compass property points there (client/EndInstrumentsClient).
 */
public final class EyrieSense {
    private EyrieSense() {}

    /** The nearest living Eyrie's perch (x, z), or none. */
    public record Eyrie(boolean present, int x, int z) implements CustomPacketPayload {
        public static final Type<Eyrie> TYPE = new Type<>(EndOverhaul.id("eyrie_target"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Eyrie> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Eyrie::present, ByteBufCodecs.VAR_INT, Eyrie::x, ByteBufCodecs.VAR_INT, Eyrie::z, Eyrie::new);
        static final Eyrie NONE = new Eyrie(false, 0, 0);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client side: the last Eyrie the server named, or null. */
    @Nullable
    public static volatile BlockPos clientEyrie;

    /** Server side: what each player was last sent. */
    private static final Map<UUID, Eyrie> SENT = new HashMap<>();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Eyrie.TYPE, Eyrie.STREAM_CODEC, (p, ctx) -> clientEyrie = p.present() ? new BlockPos(p.x(), 0, p.z()) : null));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) tick(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                SENT.remove(p.getUUID());
                tick(p, true);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> SENT.clear());
    }

    private static void tick(ServerPlayer p) {
        tick(p, false);
    }

    private static void tick(ServerPlayer p, boolean now) {
        if (!now && (p.tickCount + p.getId()) % EndOverhaulConfig.eyrieSyncTicks() != 0) return;
        if (p.connection == null || !p.connection.hasChannel(Eyrie.TYPE)) return;
        Eyrie want = Eyrie.NONE;
        if (EndOverhaulConfig.compassFindsEyrie() && p.level() instanceof ServerLevel sl && Level.END.equals(sl.dimension())) {
            BlockPos at = DragonSense.nearestLivingEyrie(sl, p.getX(), p.getZ());
            if (at != null) want = new Eyrie(true, at.getX(), at.getZ());
        }
        Eyrie had = SENT.get(p.getUUID());
        if (want.equals(had) || had == null && !want.present() && !now) {
            if (had == null) SENT.put(p.getUUID(), want);
            return;
        }
        SENT.put(p.getUUID(), want);
        PacketDistributor.sendToPlayer(p, want);
    }

    /** What the server last sent {@code p} (tests). */
    @Nullable
    public static Eyrie sent(ServerPlayer p) {
        return SENT.get(p.getUUID());
    }
}
