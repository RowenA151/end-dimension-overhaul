package io.github.rowena151.endoverhaul.firstsight;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import io.github.rowena151.endoverhaul.sky.Spyglasses;
import io.github.rowena151.endoverhaul.travel.PortalFrame;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * First-sight's gate lines (docs/20), server side: once every {@code firstSight.syncTicks}, each player carrying a
 * First-sight spyglass (in a hand, the inventory or a Curios slot: the server cannot see Spyglass Improvements' zoom, so
 * it sends to anyone who could look) is sent the gates within {@code firstSight.gateRange} in loaded chunks, each with a
 * line toward its pair: Rift Gates (placed pairs, the lattice's satellite-to-Eyrie pairs and the extra Rift Gates, where
 * generation put the other half when it was never moved) and End and Threshold frames, whose pair is always in the other
 * dimension, so their line goes straight up. A pair within reach of each other sends one line between them. The client draws them only while it looks through the glass
 * ({@code client/FirstSightClient}). No chunk is loaded and nothing is written.
 */
public final class FirstSight {
    private FirstSight() {}

    /** Server to client: the lines round the player in {@code dimension} (empty: none, or no glass any more). */
    public record Lines(String dimension, List<GateLine> lines) implements CustomPacketPayload {
        public static final Type<Lines> TYPE = new Type<>(EndOverhaul.id("first_sight_lines"));
        public static final StreamCodec<FriendlyByteBuf, Lines> STREAM_CODEC = StreamCodec.of((buf, l) -> {
            buf.writeUtf(l.dimension());
            buf.writeVarInt(l.lines().size());
            for (GateLine g : l.lines()) {
                buf.writeDouble(g.x());
                buf.writeDouble(g.y());
                buf.writeDouble(g.z());
                buf.writeFloat((float) g.dx());
                buf.writeFloat((float) g.dy());
                buf.writeFloat((float) g.dz());
                buf.writeFloat((float) g.length());
                buf.writeByte(g.kind() | (g.up() ? 0x10 : 0));
            }
        }, buf -> {
            String dim = buf.readUtf();
            int n = Math.min(buf.readVarInt(), 4096);
            List<GateLine> out = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
                double dx = buf.readFloat(), dy = buf.readFloat(), dz = buf.readFloat(), len = buf.readFloat();
                int b = buf.readByte();
                out.add(new GateLine(x, y, z, dx, dy, dz, len, b & 0xF, (b & 0x10) != 0));
            }
            return new Lines(dim, List.copyOf(out));
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** On the client: the latest lines. */
    public static volatile Lines clientLines = new Lines("", List.of());

    /** Players sent lines last time (so a player who puts the glass away is sent an empty set once). */
    private static final Set<UUID> SENT = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Lines.TYPE, Lines.STREAM_CODEC, (payload, ctx) -> clientLines = payload));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % EndOverhaulConfig.firstSightSyncTicks() == 0) tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> SENT.clear());
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.connection == null || !p.connection.hasChannel(Lines.TYPE)) continue;
            boolean carries = carries(p);
            if (!carries) {
                if (SENT.remove(p.getUUID())) PacketDistributor.sendToPlayer(p, new Lines(p.level().dimension().location().toString(), List.of()));
                continue;
            }
            SENT.add(p.getUUID());
            PacketDistributor.sendToPlayer(p, new Lines(p.level().dimension().location().toString(), lines(p.serverLevel(), p.getX(), p.getY(), p.getZ())));
        }
    }

    /** Whether {@code p} carries a First-sight spyglass anywhere it could look through it: hands, inventory, a Curios slot. */
    public static boolean carries(Player p) {
        for (ItemStack s : p.getInventory().items) if (Spyglasses.isGlass(s) && Spyglasses.firstSight(p, s)) return true;
        for (ItemStack s : p.getInventory().offhand) if (Spyglasses.isGlass(s) && Spyglasses.firstSight(p, s)) return true;
        for (ItemStack s : Spyglasses.worn(p)) if (Spyglasses.firstSight(p, s)) return true;
        return false;
    }

    /** The gate lines round (x, y, z) in {@code level}: nearest first, at most {@code firstSight.maxLines}. */
    public static List<GateLine> lines(ServerLevel level, double x, double y, double z) {
        int range = EndOverhaulConfig.firstSightGateRange();
        List<GateLine> out = new ArrayList<>();
        Set<BlockPos> frames = new HashSet<>();
        int tried = 0;
        double r2 = (double) range * range;
        for (int cx = ((int) Math.floor(x) - range) >> 4; cx <= ((int) Math.floor(x) + range) >> 4; cx++)
            for (int cz = ((int) Math.floor(z) - range) >> 4; cz <= ((int) Math.floor(z) + range) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof RiftGateBlockEntity gate) || gate.pair() == null) continue;
                    BlockPos p = be.getBlockPos();
                    if (sq(p.getX() + 0.5 - x) + sq(p.getZ() + 0.5 - z) > r2) continue;
                    GateLine l = riftLine(level, p, gate);
                    if (l != null) out.add(l);
                }
                // End and Threshold frames, lit or not: a palette check skips nearly every section.
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection sec = sections[i];
                    if (sec.hasOnlyAir() || !sec.maybeHas(PortalFrame::frameBlock)) continue;
                    int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
                    for (int ly = 0; ly < 16; ly++)
                        for (int lx = 0; lx < 16; lx++)
                            for (int lz = 0; lz < 16; lz++) {
                                if (!PortalFrame.frameBlock(sec.getBlockState(lx, ly, lz))) continue;
                                BlockPos p = new BlockPos((cx << 4) + lx, baseY + ly, (cz << 4) + lz);
                                if (frames.contains(p) || sq(p.getX() + 0.5 - x) + sq(p.getZ() + 0.5 - z) > r2) continue;
                                if (++tried > 256) continue; // a heap of loose frame blocks: stop testing them
                                PortalFrame f = PortalFrame.at(level, p);
                                if (f == null) continue;
                                frames.addAll(f.ring());
                                double fx = f.corner().getX() + f.size() / 2.0, fz = f.corner().getZ() + f.size() / 2.0;
                                GateLine l = GateLine.up(fx, f.corner().getY() + 0.8, fz, GateLine.FRAME, EndOverhaulConfig.firstSightUpLength());
                                if (l != null) out.add(l);
                            }
                }
            }
        return GateLine.withoutOverlaps(GateLine.nearest(out, x, y, z, EndOverhaulConfig.firstSightMaxLines()));
    }

    /** The line from the Rift Gate half at {@code pos} toward its pair, or null when the pair has no place (a loose Tether). */
    @Nullable
    static GateLine riftLine(ServerLevel level, BlockPos pos, RiftGateBlockEntity gate) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        String[] dim = new String[1];
        double[] at = partner(level.getServer(), gate.pair(), gate.side(), gate.lattice(), gate.extra(), pos.getY(), dim);
        if (at == null) return null;
        if (!dim[0].equals(level.dimension().location().toString())) return GateLine.up(x, y, z, GateLine.RIFT, EndOverhaulConfig.firstSightUpLength());
        return GateLine.toward(x, y, z, at[0], at[1], at[2], GateLine.RIFT, EndOverhaulConfig.firstSightLineLength());
    }

    /**
     * Where the other half of {@code pair} stands (block centre) and its dimension in {@code dimOut}: as the registry has
     * it placed, else (never moved) where generation put it for a lattice or an extra pair; null for a loose half. A pair
     * tuned to the Dead Lattice leads into its pocket: another dimension. Reads only the registry and the seeded lattice.
     */
    @Nullable
    static double[] partner(MinecraftServer server, UUID pair, int side, @Nullable String latticeRef, @Nullable String extraRef, int y, String[] dimOut) {
        RiftNetwork.Pair p = RiftRegistry.network(server).pair(pair).orElse(null);
        int other = 1 - side;
        if (p != null) {
            if (io.github.rowena151.endoverhaul.deadlattice.DeadLattice.DIM.equals(p.tuning())) {
                dimOut[0] = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.DIM;
                return new double[] {0, 0, 0};
            }
            RiftNetwork.Place at = p.half(other).placed();
            if (at != null) {
                dimOut[0] = at.dimension();
                return new double[] {at.x() + 0.5, at.y() + 0.5, at.z() + 0.5};
            }
            if (p.half(other).moved()) return null; // lifted and not set down again: no place to point at
            if (latticeRef == null) latticeRef = p.lattice();
            if (extraRef == null) extraRef = p.extra();
        }
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        int[] xz = null;
        try {
            if (latticeRef != null) {
                Satellite s = RiftLattice.fromRef(l, latticeRef);
                xz = other == 0 ? RiftLattice.satelliteHalf(s, e) : RiftLattice.eyrieHalf(l.cluster(s.cell()), s, e);
            } else if (extraRef != null) {
                RiftExtras.Extra x = RiftExtraGates.fromRef(l, extraRef);
                ServerLevel end = server.getLevel(Level.END);
                if (x != null) xz = other == 0 || end == null ? x.half(other) : RiftExtraGates.leadsTo(end, x, true);
            }
        } catch (RuntimeException ex) {
            return null; // a ref from another lattice setting
        }
        if (xz == null) return null;
        dimOut[0] = Level.END.location().toString();
        return new double[] {xz[0] + 0.5, y + 0.5, xz[1] + 0.5};
    }

    private static double sq(double v) {
        return v * v;
    }
}
