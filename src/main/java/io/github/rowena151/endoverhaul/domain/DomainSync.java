package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Tells a client whether its player is inside an active domain, where the nearest domain's breath layer
 * hangs (centre and radius in End blocks, and whether its storm is whole, breaking or gathering), so it can draw the layer from below or from outside, and the domains that
 * give life round it (centre, radius, their dragons' strength), so it can work out the life value anywhere near with
 * the same pure sum the server uses. The client works out the tide height from its own day time.
 */
public final class DomainSync {
    private DomainSync() {}

    /** On the client: whether the local player is in an active domain. Plain data, no client classes. */
    public static volatile boolean clientInDomain;
    /** On the client: the server's cloud mean and tide amplitude, so the layer is drawn where grounding stops. */
    public static volatile int clientCloudMean = 160, clientTideAmplitude = 16;
    /** On the client: the breath layer in view (centre x, z and radius in End blocks; radius 0 when none is near). */
    public static volatile int clientLayerX, clientLayerZ, clientLayerRadius;
    /** On the client: what that layer's storm is doing, and since which game tick ({@link StormBreak}). */
    public static volatile Storm clientStorm = Storm.WHOLE;

    /** A storm's phase and the game tick it began (0 for a whole storm, so nothing is resent while it stays one). */
    public record Storm(StormBreak.Phase phase, long since) {
        public static final Storm WHOLE = new Storm(StormBreak.Phase.WHOLE, 0);

        static Storm of(@javax.annotation.Nullable DomainRegistry.Entry entry, long now) {
            StormBreak.Phase p = Domains.stormPhase(entry, now);
            return p == StormBreak.Phase.WHOLE ? WHOLE : new Storm(p, entry.stateSince());
        }
    }

    /** On the client: the domains giving life round the player (End blocks, strength 0..1). */
    public static volatile List<DomainLife.Source> clientSources = List.of();

    /**
     * On the client: the life value at (x, z) in dimension {@code dim} (the client level's), from the domains the server
     * last sent; 0 outside the End, so nothing the End's life drives (haze, breath, music) can follow a player out.
     */
    public static double clientLife(@javax.annotation.Nullable net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, double x, double z) {
        if (dim != net.minecraft.world.level.Level.END) return 0;
        return DomainLife.life(x, z, clientSources, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lifeShape());
    }

    /** Strengths are sent in 64ths, so a fading domain resends a little at a time, not every second. */
    private static final int STEPS = 64;

    /** The sources as they go over the wire: whole-block centres and radii, strength in 64ths (none at 0). */
    public static List<DomainLife.Source> quantise(List<DomainLife.Source> in) {
        List<DomainLife.Source> out = new ArrayList<>(in.size());
        for (DomainLife.Source s : in) {
            int q = (int) Math.round(Math.max(0, Math.min(1, s.strength())) * STEPS);
            if (q > 0) out.add(new DomainLife.Source(Math.floor(s.x()), Math.floor(s.z()), Math.floor(s.radius()), q / (double) STEPS));
        }
        return out;
    }

    public record InDomain(boolean active, int cloudMean, int tideAmplitude, int layerX, int layerZ, int layerRadius, Storm storm,
            List<DomainLife.Source> sources) implements CustomPacketPayload {
        public static final Type<InDomain> TYPE = new Type<>(EndOverhaul.id("in_domain"));
        public static final StreamCodec<FriendlyByteBuf, InDomain> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBoolean(p.active());
            buf.writeVarInt(p.cloudMean());
            buf.writeVarInt(p.tideAmplitude());
            buf.writeInt(p.layerX());
            buf.writeInt(p.layerZ());
            buf.writeVarInt(p.layerRadius());
            buf.writeByte(p.storm().phase().ordinal());
            buf.writeLong(p.storm().since());
            buf.writeVarInt(p.sources().size());
            for (DomainLife.Source s : p.sources()) {
                buf.writeInt((int) s.x());
                buf.writeInt((int) s.z());
                buf.writeVarInt((int) s.radius());
                buf.writeByte((int) Math.round(s.strength() * STEPS));
            }
        }, buf -> {
            boolean active = buf.readBoolean();
            int mean = buf.readVarInt(), amp = buf.readVarInt(), lx = buf.readInt(), lz = buf.readInt(), lr = buf.readVarInt();
            Storm storm = new Storm(StormBreak.Phase.byOrdinal(buf.readByte()), buf.readLong());
            int n = Math.min(64, buf.readVarInt());
            List<DomainLife.Source> sources = new ArrayList<>(n);
            for (int i = 0; i < n; i++)
                sources.add(new DomainLife.Source(buf.readInt(), buf.readInt(), buf.readVarInt(), (buf.readByte() & 0xFF) / (double) STEPS));
            return new InDomain(active, mean, amp, lx, lz, lr, storm, List.copyOf(sources));
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1")
                .playToClient(InDomain.TYPE, InDomain.STREAM_CODEC, (payload, ctx) -> {
                    clientCloudMean = payload.cloudMean();
                    clientTideAmplitude = payload.tideAmplitude();
                    clientInDomain = payload.active();
                    clientLayerX = payload.layerX();
                    clientLayerZ = payload.layerZ();
                    clientLayerRadius = payload.layerRadius();
                    clientStorm = payload.storm();
                    clientSources = payload.sources();
                }));
    }

    /** {@code layer}: {x, z, radius} of the living domain whose breath layer is in view, or null. */
    public static void send(ServerPlayer p, boolean active, @javax.annotation.Nullable int[] layer) {
        send(p, active, layer, Storm.WHOLE, List.of());
    }

    /** As {@link #send(ServerPlayer, boolean, int[])}, with what the layer's storm is doing and the life sources round the player ({@link #quantise}d). */
    public static void send(ServerPlayer p, boolean active, @javax.annotation.Nullable int[] layer, Storm storm, List<DomainLife.Source> sources) {
        if (p.connection == null || !p.connection.hasChannel(InDomain.TYPE)) return; // a test player, or a client without the mod
        PacketDistributor.sendToPlayer(p, new InDomain(active, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cloudMean(),
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.tideAmplitude(), layer == null ? 0 : layer[0], layer == null ? 0 : layer[1],
                layer == null ? 0 : layer[2], storm, List.copyOf(sources)));
    }
}
