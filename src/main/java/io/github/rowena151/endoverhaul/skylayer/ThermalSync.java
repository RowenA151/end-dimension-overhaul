package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Tells each player near a High Roost where its Breath Thermals stand and which way they blow (docs/22), so the client can
 * draw them ({@code client/ThermalView}): the client has no seed to work them out from. Checked once a second and sent
 * only on a change (coming near a Roost, the fight starting or ending, the dragon's death), so it costs nothing to keep up.
 */
public final class ThermalSync {
    private ThermalSync() {}

    /** The thermals to draw: four numbers each (x, z, bottom y, top y); {@code down} while the dragon fights. */
    public record View(int[] columns, boolean down) implements CustomPacketPayload {
        public static final View EMPTY = new View(new int[0], false);
        public static final Type<View> TYPE = new Type<>(EndOverhaul.id("breath_thermals"));
        public static final StreamCodec<FriendlyByteBuf, View> STREAM_CODEC = StreamCodec.of((buf, v) -> {
            buf.writeVarIntArray(v.columns());
            buf.writeBoolean(v.down());
        }, buf -> new View(buf.readVarIntArray(256), buf.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        boolean same(View o) {
            return down == o.down && java.util.Arrays.equals(columns, o.columns);
        }
    }

    /** On the client: what to draw now (plain data, no client classes). */
    public static volatile View client = View.EMPTY;

    private static final Map<UUID, View> SENT = new HashMap<>();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(View.TYPE, View.STREAM_CODEC, (payload, ctx) -> client = payload));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 20 == 13) tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> SENT.clear());
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.connection == null || !p.connection.hasChannel(View.TYPE)) continue;
            View now = p.level().dimension() == Level.END ? view(p.serverLevel(), p.getX(), p.getZ()) : View.EMPTY, last = SENT.getOrDefault(p.getUUID(), View.EMPTY);
            if (now.same(last)) continue;
            SENT.put(p.getUUID(), now);
            PacketDistributor.sendToPlayer(p, now);
        }
    }

    /** The thermals a player at End (x, z) can see: those of the Roost within the view distance, while its dragon lives. */
    public static View view(ServerLevel level, double x, double z) {
        ClusterLattice l = EndLattice.get(level.getServer());
        SkyLayout.Params p = SkyConfig.layout();
        if (!SkyConfig.thermals() || !SkyLayout.nearRoost(l, p, x, z, SkyConfig.thermalViewDistance())) return View.EMPTY;
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(x / e, z / e);
        if (!Domains.living(level, c.main())) return View.EMPTY;
        return new View(columns(SkyLayout.roost(l, p, c), SkyConfig.thermalBottom()), SkyRuntime.fighting(level, c));
    }

    /** A Roost's thermals as {@link View#columns}. */
    static int[] columns(SkyLayout.Roost r, int bottom) {
        int[] out = new int[r.thermals().size() * 4];
        for (int i = 0; i < r.thermals().size(); i++) {
            int[] t = r.thermals().get(i);
            out[i * 4] = t[0];
            out[i * 4 + 1] = t[1];
            out[i * 4 + 2] = bottom;
            out[i * 4 + 3] = t[2];
        }
        return out;
    }
}
