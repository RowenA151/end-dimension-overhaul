package io.github.rowena151.endoverhaul.migration;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.config.MigrationConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The skyfish's migration in the running world (docs/22). The routes come from {@link MigrationMap}, worked out off the
 * server thread. Where each school is on its route is a function of the world's clock; one that comes near a player
 * there is brought into the world on the spot and goes on its way, and is let go again out of sight. Nothing is saved.
 * Players are told the routes near them, so their client can draw the current and be carried by it (skylife/Slipstream).
 */
public final class Migrations {
    private Migrations() {}

    /** One stretch of route and what it is. */
    public record Stretch(MigrationMap.Key key, MigrationRoute route) {}

    /** The {@code n}th school of a route line. */
    private record Slot(MigrationMap.Key line, long n) {}

    /** The legs of a line, for a school that goes along it. */
    @FunctionalInterface
    public interface Track {
        /** Null while it is not worked out yet (asking for it sees to that), or if there is no way. */
        @Nullable
        MigrationRoute leg(long leg);

        /** Whether there is no way along {@code leg}: the line stops short of it. */
        default boolean ends(long leg) {
            return false;
        }
    }

    /** Squares of sky, this wide, whose routes are looked up together. */
    private static final int AREA = 128;

    private record Area(int i, int j, boolean deep) {}

    private static final class World {
        final MigrationMap map;
        final Map<MigrationMap.Key, Optional<MigrationRoute>> routes = new ConcurrentHashMap<>();
        final Map<Area, List<Stretch>> areas = new HashMap<>();
        final java.util.Set<MigrationMap.Key> asked = ConcurrentHashMap.newKeySet();
        final Map<Slot, List<Skyfish>> out = new HashMap<>();
        final Map<Slot, Long> gone = new HashMap<>();

        World(ServerLevel end) {
            map = new MigrationMap(EndLattice.get(end.getServer()), SkyConfig.layout(), MigrationConfig.params(end.getMaxBuildHeight() - 12),
                    io.github.rowena151.endoverhaul.worldgen.DeepVoid.of(EndLattice.get(end.getServer())));
        }

        /** The route of {@code k}, worked out if need be (slow: worker threads only). */
        Optional<MigrationRoute> route(MigrationMap.Key k) {
            Optional<MigrationRoute> r = routes.get(k);
            if (r != null) return r;
            r = Optional.ofNullable(map.plan(k));
            if (routes.size() > 512) routes.clear();
            routes.put(k, r);
            return r;
        }

        /** Has {@code k} worked out, if it is not. */
        void ask(MigrationMap.Key k) {
            if (routes.containsKey(k) || !asked.add(k)) return;
            Util.backgroundExecutor().execute(() -> {
                try {
                    route(k);
                } catch (RuntimeException e) {
                    EndOverhaul.LOGGER.error("No migration route {}", k, e);
                    routes.put(k, Optional.empty());
                } finally {
                    asked.remove(k);
                }
            });
        }

        /** The stretches of {@code a}; those not worked out yet turn up in it one by one, the nearest first. */
        List<Stretch> area(Area a) {
            if (areas.size() > 256) areas.clear();
            return areas.computeIfAbsent(a, key -> {
                List<Stretch> all = new CopyOnWriteArrayList<>();
                Util.backgroundExecutor().execute(() -> {
                    try {
                        int range = MigrationConfig.view() + AREA;
                        double x = (a.i() + 0.5) * AREA, z = (a.j() + 0.5) * AREA;
                        List<MigrationMap.Key> keys = new ArrayList<>(a.deep() ? map.nearDeep(x, z, range) : map.near(x, z, range));
                        Map<MigrationMap.Key, Double> off = new HashMap<>();
                        for (MigrationMap.Key k : keys) off.put(k, map.rough(k, x, z));
                        keys.sort(java.util.Comparator.comparing(off::get));
                        for (MigrationMap.Key k : keys) route(k).ifPresent(r -> all.add(new Stretch(k, r)));
                    } catch (RuntimeException e) {
                        EndOverhaul.LOGGER.error("No migration routes in {}", a, e);
                    }
                });
                return all;
            });
        }
    }

    @Nullable
    private static World world;

    private static World world(ServerLevel end) {
        if (world == null) world = new World(end);
        return world;
    }

    public static MigrationMap map(ServerLevel end) {
        return world(end).map;
    }

    /** The stretches round (x, z), in the sky or in the deep void, that are worked out; asks for those that are not. */
    public static List<Stretch> round(ServerLevel end, double x, double z, boolean deep) {
        return world(end).area(new Area((int) Math.floor(x / AREA), (int) Math.floor(z / AREA), deep));
    }

    /** Whether height {@code y} is where the undertows matter. */
    public static boolean deep(double y) {
        return y < MigrationConfig.deepBelow();
    }

    private static boolean sky(double y) {
        return SkyConfig.islands() && y >= SkyConfig.veilBottom();
    }

    /** The undertows round {@code p}, on their own client or on the server. */
    public static List<MigrationRoute> undertows(net.minecraft.world.entity.player.Player p) {
        if (!MigrationConfig.on() || !deep(p.getY()) || p.level().dimension() != Level.END) return List.of();
        List<MigrationRoute> out = new ArrayList<>();
        if (p.level() instanceof ServerLevel end) for (Stretch s : round(end, p.getX(), p.getZ(), true)) out.add(s.route());
        else for (Shown s : client.routes()) if (s.kind() == MigrationMap.Kind.UNDERTOW) out.add(s.route());
        return out;
    }

    /** The fish that travel a kind of route. */
    public static Skyfish.Species species(MigrationMap.Kind k) {
        return switch (k) {
            case FLYWAY -> Skyfish.Species.SKYRAY;
            case ROUND -> Skyfish.Species.MOONFISH;
            case CLIMB -> Skyfish.Species.SKYLANCE;
            case UNDERTOW -> Skyfish.Species.GLOAMFISH;
        };
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional().playToClient(View.TYPE, View.STREAM_CODEC, (payload, ctx) -> client = payload));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 20 != 9) return;
            Skyfish.sweep();
            tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            SENT.remove(e.getEntity().getUUID());
            CARRIED.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            world = null;
            Skyfish.forget();
            SENT.clear();
            CARRIED.clear();
        });
    }

    private static void tick(MinecraftServer server) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null || !MigrationConfig.on()) return;
        boolean spawn = end.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        if (world != null) sweep(world, end.getGameTime());
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            // Over the deep void, wherever they stand, its undertows are made ready and shown: a fall down there takes two seconds.
            boolean here = p.level() == end, sky = sky(p.getY()), in = here && (sky || deep(p.getY()));
            List<Stretch> near = here ? round(end, p.getX(), p.getZ(), !sky) : List.of();
            if (here) {
                // Where they will be in five seconds, so a fast glider finds the next stretch ready.
                Vec3 v = p.getKnownMovement().scale(100);
                round(end, p.getX() + v.x, p.getZ() + v.z, !sky);
            }
            show(p, near);
            if (!in || p.isSpectator()) continue;
            carry(p, near);
            if (spawn) for (Stretch s : near) bring(end, p, s);
        }
    }

    // ---- the schools ----

    /** Forgets schools that are out of the world; one that was mostly killed stays away a while. */
    private static void sweep(World w, long now) {
        w.gone.values().removeIf(t -> t <= now);
        w.out.entrySet().removeIf(e -> {
            if (e.getValue().stream().anyMatch(f -> !f.isRemoved())) return false;
            long dead = e.getValue().stream().filter(Skyfish::isDeadOrDying).count();
            if (dead * 2 >= e.getValue().size()) w.gone.put(e.getKey(), now + MigrationConfig.regroupTicks());
            return true;
        });
    }

    /** Ticks a school takes over stretch {@code s}. */
    public static double ticks(MigrationMap map, Stretch s) {
        double pace = MigrationConfig.lane(s.key().kind()).pace();
        return (s.route().closed() ? s.route().length() : map.params().flywayCell()) / pace;
    }

    /** Brings into the world the schools whose clock has them on {@code s}, in reach of {@code p}. Public for tests. */
    public static List<Skyfish> bring(ServerLevel end, ServerPlayer p, Stretch s) {
        World w = world(end);
        MigrationConfig.Lane lane = MigrationConfig.lane(s.key().kind());
        int per = lane.schools();
        if (per <= 0) return List.of();
        double ticks = ticks(w.map, s);
        long now = end.getGameTime(), first = w.map.firstOn(s.key(), per, ticks, now);
        List<Skyfish> all = new ArrayList<>();
        for (long n = first; n < first + per; n++) {
            Slot slot = new Slot(MigrationMap.line(s.key()), n);
            if (w.out.containsKey(slot) || w.gone.containsKey(slot)) continue;
            double at = w.map.at(s.key(), n, per, ticks, now);
            Vec3 spot = vec(s.route().point(at - Math.floor(at)));
            double d = spot.distanceTo(p.position());
            if (d < MigrationConfig.appearMin() || d > MigrationConfig.appearMax()) continue;
            // In the ticking world with some way to go in it: at its edge the school would be let go at once.
            Vec3 on = spot.add(vec(s.route().heading(at - Math.floor(at))).scale(24));
            if (!end.isPositionEntityTicking(BlockPos.containing(spot)) || !end.isPositionEntityTicking(BlockPos.containing(on))) continue;
            int count = lane.countMin() + end.random.nextInt(lane.countMax() - lane.countMin() + 1);
            List<Skyfish> school = Skyfish.migrate(end, species(s.key().kind()), track(w, s), at, s.route().length() / ticks, count);
            if (school.isEmpty()) continue;
            w.out.put(slot, school);
            all.addAll(school);
        }
        return all;
    }

    private static Track track(World w, Stretch s) {
        if (s.route().closed()) return leg -> s.route();
        MigrationMap.Key k = s.key();
        return new Track() {
            @Override
            public MigrationRoute leg(long leg) {
                if (leg == k.leg()) return s.route();
                MigrationMap.Key next = new MigrationMap.Key(k.kind(), k.axis(), k.line(), leg);
                Optional<MigrationRoute> r = w.routes.get(next);
                if (r == null) w.ask(next); // not yet, or forgotten since
                return r == null ? null : r.orElse(null);
            }

            @Override
            public boolean ends(long leg) {
                Optional<MigrationRoute> r = w.routes.get(new MigrationMap.Key(k.kind(), k.axis(), k.line(), leg));
                return r != null && r.isEmpty();
            }
        };
    }

    public static Vec3 vec(double[] p) {
        return new Vec3(p[0], p[1], p[2]);
    }

    // ---- being carried, for the advancement ----

    private record Ride(MigrationMap.Key line, Vec3 at, double gone) {}

    private static final Map<UUID, Ride> CARRIED = new HashMap<>();

    private static void carry(ServerPlayer p, List<Stretch> near) {
        Ride was = CARRIED.remove(p.getUUID());
        if (!p.isFallFlying()) return;
        for (Stretch s : near) {
            if (s.key().kind() != MigrationMap.Kind.FLYWAY) continue;
            MigrationRoute.Near n = s.route().near(p.getX(), p.getY(), p.getZ());
            if (n.distance() > MigrationConfig.lane(s.key().kind()).radius() * 2) continue;
            MigrationMap.Key line = MigrationMap.line(s.key());
            double gone = 0;
            if (was != null && was.line().equals(line)) gone = Math.max(0, was.gone() + p.position().subtract(was.at()).dot(vec(s.route().heading(n.along()))));
            if (gone >= MigrationConfig.advancementBlocks()) ModAdvancements.moment(p, Moment.FLYWAY_RIDDEN);
            CARRIED.put(p.getUUID(), new Ride(line, p.position(), gone));
            // At a waypoint two flyways meet: stay with the one they were on.
            if (was == null || was.line().equals(line)) return;
        }
    }

    // ---- telling the client ----

    /** A stretch as the client knows it. */
    public record Shown(MigrationMap.Kind kind, MigrationRoute route) {}

    /** The routes round a player. */
    public record View(List<Shown> routes) implements CustomPacketPayload {
        public static final View EMPTY = new View(List.of());
        public static final Type<View> TYPE = new Type<>(EndOverhaul.id("migration_routes"));
        /** Points go as steps from the last, in quarter blocks. */
        private static final double GRAIN = 4;
        public static final StreamCodec<FriendlyByteBuf, View> STREAM_CODEC = StreamCodec.of((buf, v) -> buf.writeCollection(v.routes(), (b, s) -> {
            b.writeEnum(s.kind());
            b.writeBoolean(s.route().closed());
            b.writeVarInt(s.route().points().length);
            int[] was = new int[3];
            for (double[] p : s.route().points())
                for (int k = 0; k < 3; k++) {
                    int q = (int) Math.round(p[k] * GRAIN), d = q - was[k];
                    b.writeVarInt(d << 1 ^ d >> 31);
                    was[k] = q;
                }
        }), buf -> new View(buf.readList(b -> {
            MigrationMap.Kind kind = b.readEnum(MigrationMap.Kind.class);
            boolean closed = b.readBoolean();
            int n = b.readVarInt();
            if (n < 4 || n > 65536) throw new io.netty.handler.codec.DecoderException("a migration route of " + n + " points");
            double[][] pts = new double[n][3];
            int[] was = new int[3];
            for (double[] p : pts)
                for (int k = 0; k < 3; k++) {
                    int d = b.readVarInt();
                    was[k] += d >>> 1 ^ -(d & 1);
                    p[k] = was[k] / GRAIN;
                }
            return new Shown(kind, new MigrationRoute(pts, closed));
        })));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** On the client: the routes round the player (plain data, no client classes). */
    public static volatile View client = View.EMPTY;

    private static final Map<UUID, List<MigrationMap.Key>> SENT = new HashMap<>();

    /** Sends {@code p} the routes in sight when one it lacks comes into it, and none once it has left the End. The sky's and the deep void's are never mixed. */
    private static void show(ServerPlayer p, List<Stretch> near) {
        if (p.connection == null || !p.connection.hasChannel(View.TYPE)) return;
        List<MigrationMap.Key> has = SENT.getOrDefault(p.getUUID(), List.of());
        if (p.level().dimension() != Level.END) {
            if (has.isEmpty()) return;
            SENT.remove(p.getUUID());
            PacketDistributor.sendToPlayer(p, View.EMPTY);
            return;
        }
        // Some way past where it is drawn, so it is there when it is wanted.
        List<Stretch> seen = near.stream().filter(s -> s.route().near(p.getX(), p.getY(), p.getZ()).distance() < MigrationConfig.view() + 64).toList();
        List<MigrationMap.Key> keys = seen.stream().map(Stretch::key).toList();
        if (keys.isEmpty() ? has.isEmpty() : has.containsAll(keys) && has.get(0).kind().deep() == keys.get(0).kind().deep()) return;
        SENT.put(p.getUUID(), keys);
        PacketDistributor.sendToPlayer(p, new View(seen.stream().map(s -> new Shown(s.key().kind(), s.route())).toList()));
    }
}
