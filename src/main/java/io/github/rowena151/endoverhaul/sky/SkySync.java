package io.github.rowena151.endoverhaul.sky;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Sends every player the raw sky graph (docs/06): the same for everyone, so a friend at home sees a link the moment
 * it is lit. Every gate of the clusters within the Amethyst Spyglass's range of any player (and the spawn cluster) is in
 * it, lit or not ({@link #clustersInView}): every constellation shows from the start. The server rebuilds it once a
 * second and sends it only when it changed (an unlock, a move, a break, a player reaching new clusters), and to each
 * player as they join.
 */
public final class SkySync {
    private SkySync() {}

    /** On the client: the latest graph and the server's sky settings. Plain data, no client classes. */
    public static volatile Graph clientGraph = Graph.EMPTY;

    private static List<SkyGraph.Node> lastSent;
    private static boolean warnedCap;

    /**
     * The graph and the settings the client needs to draw it the way the server sees it: the Overworld-to-End scale,
     * the halfway distances, how far the eye, a spyglass and an Amethyst Spyglass see (End blocks) and the share of
     * that over which lights fade, how near gates merge into one star and how near stars join into a constellation (so a
     * client's own config cannot disagree with the server's). The nodes are the raw gates; the client merges them into
     * stars once per graph ({@link SkyStars}, cached in {@link #stars}).
     */
    public record Graph(List<SkyGraph.Node> nodes, double viewerScale, double halfway, double eyeRange, double spyglassRange,
            double amethystRange, double rangeFade, double mergeBlocks, double linkBlocks, long nameSeed) implements CustomPacketPayload {
        public static final Graph EMPTY = new Graph(List.of(), 8.0, 8000, 32000, 40000, 56000, 0.3, 256, 6000, 0L);
        public static final Type<Graph> TYPE = new Type<>(EndOverhaul.id("sky_graph"));
        public static final StreamCodec<FriendlyByteBuf, Graph> STREAM_CODEC = StreamCodec.of((buf, g) -> {
            buf.writeDouble(g.viewerScale());
            buf.writeDouble(g.halfway());
            buf.writeDouble(g.eyeRange());
            buf.writeDouble(g.spyglassRange());
            buf.writeDouble(g.amethystRange());
            buf.writeDouble(g.rangeFade());
            buf.writeDouble(g.mergeBlocks());
            buf.writeDouble(g.linkBlocks());
            buf.writeLong(g.nameSeed());
            buf.writeVarInt(g.nodes().size());
            for (SkyGraph.Node n : g.nodes()) {
                // Floats: a light millions of blocks out moves by a few blocks at most, far below a pixel of sky.
                buf.writeFloat((float) n.x());
                buf.writeFloat((float) n.z());
                buf.writeByte(n.kind().ordinal() | n.tint().ordinal() << 2 | (n.flicker() ? 0x20 : 0) | (n.anyLength() ? 0x40 : 0));
                buf.writeLong(n.id());
                buf.writeLong(n.partner());
            }
        }, buf -> {
            double scale = buf.readDouble(), halfway = buf.readDouble(), eye = buf.readDouble(), glass = buf.readDouble(),
                    amethyst = buf.readDouble(), fade = buf.readDouble(), merge = buf.readDouble(), link = buf.readDouble();
            long nameSeed = buf.readLong();
            int size = Math.min(buf.readVarInt(), 65536);
            List<SkyGraph.Node> nodes = new ArrayList<>(size);
            SkyGraph.Kind[] kinds = SkyGraph.Kind.values();
            SkyGraph.Tint[] tints = SkyGraph.Tint.values();
            for (int i = 0; i < size; i++) {
                double x = buf.readFloat(), z = buf.readFloat();
                int b = buf.readByte();
                long id = buf.readLong(), partner = buf.readLong();
                nodes.add(new SkyGraph.Node(x, z, kinds[(b & 3) % kinds.length], tints[(b >> 2 & 7) % tints.length], (b & 0x20) != 0, id, 1, partner, (b & 0x40) != 0));
            }
            return new Graph(List.copyOf(nodes), scale, halfway, eye, glass, amethyst, fade, merge, link, nameSeed);
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        /** The graph's gates as stars and constellations, worked out the first time they are asked for. */
        public SkyStars.Sky stars() {
            StarCache c = starCache;
            if (c != null && c.of() == this) return c.sky();
            // The last sky's leads stay leads, so a gate added near a star never moves it or renames it.
            SkyStars.Sky s = SkyStars.of(nodes, mergeBlocks, linkBlocks, c == null ? null : c.sky());
            starCache = new StarCache(this, s);
            return s;
        }
    }

    /** A graph and its stars, written as one so a reader never pairs one graph with another's stars. */
    private record StarCache(Graph of, SkyStars.Sky sky) {}

    /** The stars of the last graph asked ({@link Graph#stars}): records cannot hold a cache of their own. */
    private static volatile StarCache starCache;

    /**
     * Gates the Rift network does not hold, shown as stars all the same: a later system's gates (shrines, extra Rift
     * Gates) add a source here and become stars with no change to the sky. Each source answers every second on the
     * server thread; give each gate a stable {@code id} (its name and visits hang on it), its place in its own
     * dimension, and its End-space position in the node ({@link #gateStar} works that out).
     */
    @FunctionalInterface
    public interface StarSource {
        /** The gates the source holds (lit or placed): shown before any planned gate. */
        List<SkyGraph.Placed> stars(MinecraftServer server);

        /**
         * Gates planned among {@code clusters} that no one has touched yet: shown dim, with the dormant lattice links,
         * nearest a player first ({@link SkyGraph#fill}).
         */
        default List<SkyGraph.Placed> planned(MinecraftServer server, List<Cluster> clusters) {
            return List.of();
        }
    }

    private static final List<StarSource> SOURCES = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Adds a source of gates to the sky (call once, at mod construction). */
    public static void addSource(StarSource source) {
        SOURCES.add(source);
    }

    /**
     * One gate in {@code dimension} at block (x, z) as a sky node, at its place in End space (Overworld x8, Nether x64),
     * joined to the light {@code partner}, the other half of its pair (0: none), however far that is with {@code anyLength};
     * null if the dimension has no place in End space.
     */
    @javax.annotation.Nullable
    public static SkyGraph.Placed gateStar(String dimension, int x, int z, SkyGraph.Kind kind, SkyGraph.Tint tint, long id, long partner, boolean anyLength) {
        double[] end = EndOverhaulConfig.scale().scale(dimension, io.github.rowena151.endoverhaul.scale.DimensionScale.END, x + 0.5, z + 0.5).orElse(null);
        if (end == null) return null;
        return new SkyGraph.Placed(new SkyGraph.Node(end[0], end[1], kind, tint, false, id, 1, partner, anyLength), dimension, x + 0.5, z + 0.5);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("5").optional()
                .playToClient(Graph.TYPE, Graph.STREAM_CODEC, (payload, ctx) -> clientGraph = payload)
                .playToClient(SkyLore.Known.TYPE, SkyLore.Known.STREAM_CODEC, (payload, ctx) -> clientKnown = payload)
                .playToServer(SkyLore.Scan.TYPE, SkyLore.Scan.STREAM_CODEC, (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer p) SkyLore.scanned(p, payload.id(), payload.hotkey());
                }));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 20 == 0) tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && canReceive(p)) {
                PacketDistributor.sendToPlayer(p, payload(p.server, graph(p.server)));
                SkyLore.send(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            lastSent = null;
            showing = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
            byId = java.util.Map.of();
            serverSky = SkyStars.Sky.EMPTY;
            warnedCap = false;
        });
    }

    /** On the client: the names players gave lights, and what this player has scanned and visited. */
    public static volatile SkyLore.Known clientKnown = SkyLore.Known.EMPTY;

    /** Ids of the lights last sent (a scan of anything else is ignored). */
    private static it.unimi.dsi.fastutil.longs.LongSet showing = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();

    static boolean showing(long id) {
        return showing.contains(id);
    }

    /** The lights last sent, by id (where a locked star is). */
    private static java.util.Map<Long, SkyGraph.Node> byId = java.util.Map.of();

    /** The stars of the graph last sent, as the clients merge them (the server's own copy, for link counts). */
    private static volatile SkyStars.Sky serverSky = SkyStars.Sky.EMPTY;

    /**
     * How many real links the star standing at End (x, z) holds (within {@code sky.starMergeBlocks}; the nearest), or -1
     * if no star of the last sent graph stands there (a well, a place with no gate).
     */
    public static int linksAt(double x, double z) {
        SkyStars.Sky sky = serverSky;
        double r = Math.max(1, EndOverhaulConfig.skyStarMergeBlocks()), best = r * r;
        int found = -1;
        for (int i = 0; i < sky.stars().size(); i++) {
            SkyGraph.Node n = sky.stars().get(i);
            double dx = n.x() - x, dz = n.z() - z, d = dx * dx + dz * dz;
            if (d <= best) {
                best = d;
                found = i;
            }
        }
        return found < 0 ? -1 : sky.linkCount(found);
    }

    /** How many real links the star of light {@code id} holds, from the last sent graph; -1 if it is not shown. */
    public static int linksOf(long id) {
        SkyGraph.Node n = byId.get(id);
        return n == null ? -1 : linksAt(n.x(), n.z());
    }

    /** The lights last sent (the gates the sky shows), raw. */
    public static List<SkyGraph.Node> shown() {
        List<SkyGraph.Node> l = lastSent;
        return l == null ? List.of() : l;
    }

    /** The light {@code id} as last sent, or null. */
    @javax.annotation.Nullable
    public static SkyGraph.Node node(long id) {
        return byId.get(id);
    }

    /**
     * Runs {@code run} with {@code extra} counted among the lights last sent, then puts the sent lights back (game
     * tests: a scan of a light of their own, on the server thread within one tick).
     */
    public static void withShown(List<SkyGraph.Node> extra, Runnable run) {
        it.unimi.dsi.fastutil.longs.LongSet wasShowing = showing;
        java.util.Map<Long, SkyGraph.Node> wasById = byId;
        it.unimi.dsi.fastutil.longs.LongSet ids = new it.unimi.dsi.fastutil.longs.LongOpenHashSet(wasShowing);
        java.util.Map<Long, SkyGraph.Node> map = new java.util.HashMap<>(wasById);
        for (SkyGraph.Node n : extra) {
            ids.add(n.id());
            map.put(n.id(), n);
        }
        showing = ids;
        byId = map;
        try {
            run.run();
        } finally {
            showing = wasShowing;
            byId = wasById;
        }
    }

    /** The graph as it stands. */
    public static List<SkyGraph.Node> graph(MinecraftServer server) {
        return placed(server).stream().map(SkyGraph.Placed::node).toList();
    }

    /** The graph as it stands, with where each light really is. */
    public static List<SkyGraph.Placed> placed(MinecraftServer server) {
        List<SkyGraph.Placed> nodes = rifts(server);
        int max = EndOverhaulConfig.skyMaxNodes();
        if (nodes.size() >= max) return nodes;
        List<SkyGraph.Placed> out = new ArrayList<>(nodes);
        for (StarSource source : SOURCES) {
            if (out.size() >= max) break;
            for (SkyGraph.Placed p : source.stars(server)) {
                if (out.size() >= max) break;
                if (p != null) out.add(p);
            }
        }
        // Last, the gates nobody has touched yet, dim (the lattice links and every source's planned gates) as one list,
        // nearest a player first, so the cap only ever drops the furthest; those within a plain spyglass's reach of a
        // player always show (an old config's lower cap cannot leave the sky a player can read empty).
        ClusterLattice l = EndLattice.get(server);
        RiftNetwork net = RiftRegistry.network(server);
        List<Cluster> clusters = clustersInView(server);
        List<SkyGraph.Placed> dim = new ArrayList<>(SkyGraph.dormant(l, clusters, id -> net.pair(id).isPresent()));
        for (StarSource source : SOURCES)
            for (SkyGraph.Placed p : source.planned(server, clusters)) if (p != null) dim.add(p);
        return List.copyOf(SkyGraph.fill(out, dim, viewers(server), max, EndOverhaulConfig.skySpyglassRange(), 65536));
    }

    /** Where the online players stand in End space (those in a dimension with a place there); the spawn cluster's centre if none. */
    public static List<double[]> viewers(MinecraftServer server) {
        List<double[]> out = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            double[] end = EndOverhaulConfig.scale().scale(p.level().dimension().location().toString(),
                    io.github.rowena151.endoverhaul.scale.DimensionScale.END, p.getX(), p.getZ()).orElse(null);
            if (end != null) out.add(end);
        }
        if (out.isEmpty()) {
            ClusterLattice l = EndLattice.get(server);
            Cluster spawn = l.cluster(0, 0);
            int e = l.settings().endScale();
            out.add(new double[] {spawn.centerX() * e, spawn.centerZ() * e});
        }
        return out;
    }

    /**
     * The clusters whose gates the sky shows: every cluster with a satellite that may lie within the Amethyst
     * Spyglass's range ({@code sky.amethystSpyglassRange}, End blocks) of a player in a dimension with a place in End
     * space, and the spawn cluster; nearest to a player first. Seeded lattice only (no chunk is touched), and bounded by
     * that range, so the graph stays the clusters round the players however far the world has been explored.
     */
    public static List<Cluster> clustersInView(MinecraftServer server) {
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        double reach = EndOverhaulConfig.skyAmethystRange() / e;
        // A satellite (and its extra gates' far halves) stands up to its domain's edge and a little past it from the centre.
        double margin = l.settings().satelliteMaxDistance() + l.settings().domainMargin() + 2000.0 / e;
        int cells = (int) Math.ceil((reach + margin) / l.settings().clusterSpacing());
        List<double[]> around = new ArrayList<>();
        Cluster spawn = l.cluster(0, 0);
        around.add(new double[] {spawn.centerX(), spawn.centerZ()});
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            double[] end = EndOverhaulConfig.scale().scale(p.level().dimension().location().toString(),
                    io.github.rowena151.endoverhaul.scale.DimensionScale.END, p.getX(), p.getZ()).orElse(null);
            if (end != null) around.add(new double[] {end[0] / e, end[1] / e});
        }
        java.util.Map<Long, double[]> best = new java.util.HashMap<>();
        java.util.Map<Long, Cluster> byKey = new java.util.HashMap<>();
        for (double[] a : around)
            for (Cluster c : l.clustersAround(a[0], a[1], cells)) {
                double d = c.distance(a[0], a[1]);
                if (d > reach + margin && c != spawn) continue;
                byKey.putIfAbsent(c.cell().key(), c);
                double[] was = best.get(c.cell().key());
                if (was == null || d < was[0]) best.put(c.cell().key(), new double[] {d});
            }
        List<Cluster> out = new ArrayList<>(byKey.values());
        out.sort(java.util.Comparator.<Cluster>comparingDouble(c -> best.get(c.cell().key())[0]).thenComparingLong(c -> c.cell().key()));
        return out;
    }

    private static List<SkyGraph.Placed> rifts(MinecraftServer server) {
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        DomainRegistry domains = DomainRegistry.get(server);
        return SkyGraph.buildPlaced(RiftRegistry.network(server), EndOverhaulConfig.scale(), (x, z) -> l.domainAt(x / e, z / e)
                .map(c -> {
                    DomainRegistry.Entry entry = domains.peek(c);
                    return entry == null || entry.state() == DomainState.ACTIVE;
                }).orElse(false), (ref, side) -> {
                    io.github.rowena151.endoverhaul.lattice.Satellite sat;
                    try {
                        sat = io.github.rowena151.endoverhaul.rift.RiftLattice.fromRef(l, ref);
                    } catch (RuntimeException ex) {
                        return null; // a ref from another lattice setting
                    }
                    int[] xz = side == 0 ? io.github.rowena151.endoverhaul.rift.RiftLattice.satelliteHalf(sat, e)
                            : io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(l.cluster(sat.cell()), sat, e);
                    return new double[] {xz[0], xz[1]};
                }, EndOverhaulConfig.skyMaxNodes());
    }

    /** A vanilla client, or a test's mock player, has no sky channel: it simply sees no lights. */
    private static boolean canReceive(ServerPlayer p) {
        return p.connection != null && p.connection.hasChannel(Graph.TYPE);
    }

    /** The Overworld-to-End scale the client places the viewer by ({@link Graph#viewerScale}). */
    public static double viewerScale() {
        return EndOverhaulConfig.scale().factor(io.github.rowena151.endoverhaul.scale.DimensionScale.OVERWORLD, io.github.rowena151.endoverhaul.scale.DimensionScale.END).orElse(8.0);
    }

    /** The graph with the server's sky settings. */
    public static Graph payload(MinecraftServer server, List<SkyGraph.Node> nodes) {
        double scale = viewerScale();
        return new Graph(nodes, scale, EndOverhaulConfig.skyHalfway(), EndOverhaulConfig.skyEyeRange(),
                EndOverhaulConfig.skySpyglassRange(), EndOverhaulConfig.skyAmethystRange(), EndOverhaulConfig.skyRangeFade(), EndOverhaulConfig.skyStarMergeBlocks(), EndOverhaulConfig.skyConstellationBlocks(), SkyNames.nameSeed(server.getWorldData().worldGenOptions().seed()));
    }

    /** Sends the graph to everyone if it changed since the last send; returns whether it sent. */
    public static boolean tick(MinecraftServer server) {
        List<SkyGraph.Placed> placed = placed(server);
        SkyLore.visits(server, placed);
        List<SkyGraph.Node> now = placed.stream().map(SkyGraph.Placed::node).toList();
        if (now.equals(lastSent)) return false;
        lastSent = now;
        it.unimi.dsi.fastutil.longs.LongSet ids = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        java.util.Map<Long, SkyGraph.Node> map = new java.util.HashMap<>();
        for (SkyGraph.Node n : now) {
            ids.add(n.id());
            map.putIfAbsent(n.id(), n);
        }
        showing = ids;
        byId = map;
        serverSky = SkyStars.of(now, EndOverhaulConfig.skyStarMergeBlocks(), EndOverhaulConfig.skyConstellationBlocks(), serverSky);
        if (!warnedCap && SkyGraph.capped(now, EndOverhaulConfig.skyMaxNodes())) {
            warnedCap = true;
            EndOverhaul.LOGGER.warn("The sky shows only {} sky lights (sky.maxNodes: the registry's gates, then the untouched gates nearest the players); the rest stay dark", now.size());
        }
        Graph g = payload(server, now);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (canReceive(p)) PacketDistributor.sendToPlayer(p, g);
        return true;
    }
}
