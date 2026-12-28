package io.github.rowena151.endoverhaul.gametest;

import com.mojang.authlib.GameProfile;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.SkyHold;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What lives in the sky, as a player up there finds it: {@code ./gradlew runSmokeTest -PsmokeOnly=skywatch} (a few minutes;
 * {@code -PsmokeJvmArgs=-Dendoverhaul.skyStay=N} for N ticks a place). A player hangs in the air by an island of each sky
 * biome, on a server that runs as fast as it can, and the log tells for every kind how soon it was in sight, how much of the
 * time, how many and how near, what they were doing, and how each one left; and how far the nest of the Veilwing there lies.
 * Fails if a sky biome shows no Veilwing or no Wyrm. {@code -Dendoverhaul.skyFly=1.2} flies them instead, at so many blocks a
 * tick round a ring of {@code skyRing} (260) blocks: the {@code SKYWATCH FISH} lines then say how much of a glider's time has a
 * school in it. {@code -Dendoverhaul.skyOnly=HALO,MOULT} watches only those biomes.
 */
final class SkyWatch {
    private static final int STAY = Integer.getInteger("endoverhaul.skyStay", 6000), LOOK = 40, SIGHT = 160, NEAR = 72;
    private static final double FLY = Double.parseDouble(System.getProperty("endoverhaul.skyFly", "0")), RING = Integer.getInteger("endoverhaul.skyRing", 260);
    /** Ticks before the look begins; a flier goes round once, to have the land made. */
    private static final int LOAD = FLY > 0 ? (int) (2 * Math.PI * RING / FLY) : 200;
    private static final String[] MODES = {"soars", "looks over", "lands", "perched", "hunts", "stoops", "feeds", "in a pair", "asleep", "rears", "labours", "flies home"};

    private final MinecraftServer server;
    private final ServerLevel end;
    private final Flyer flyer;
    private final ServerPlayer watcher;
    private final Runnable passed;
    private final Map<SkyLayout.Biome, Vec3> spots;
    private final List<SkyLayout.Biome> order;
    private int spot = -1, at, looks, fishLooks, fishNear, held;
    private double way;
    private long began;
    private final Map<String, Kind> kinds = new TreeMap<>();
    private final Map<Mob, String> seen = new HashMap<>();
    private final Map<String, Integer> left = new TreeMap<>();
    private final Map<Mob, String> deaths = new HashMap<>();
    private final List<String> wrong = new ArrayList<>();
    private boolean over;

    /** What was seen of one kind at one place. */
    private static final class Kind {
        int first = -1, about, sum, most, nearest = Integer.MAX_VALUE, total;
        final Map<String, Integer> doing = new TreeMap<>();
    }

    private SkyWatch(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        spots = spots(end);
        List<String> only = List.of(System.getProperty("endoverhaul.skyOnly", "").split(","));
        order = spots.keySet().stream().filter(b -> only.contains("") || only.contains(b.name())).toList();
        flyer = player(server, end, "sky_watcher");
        watcher = flyer.player();
        next();
    }

    /** A player with a connection nobody reads the other end of. */
    record Flyer(ServerPlayer player, EmbeddedChannel wire) {
        /** Before each tick: what a client would have done. */
        void tick() {
            wire.releaseOutbound(); // no client reads them
            player.doTick();
            player.connection.chunkSender.onChunkBatchReceivedByClient(64);
        }

        void goTo(ServerLevel end, Vec3 at) {
            player.teleportTo(end, at.x, at.y, at.z, 0, 0);
            end.getChunkSource().move(player);
            player.hasChangedDimension();
        }
    }

    /** Whether the sky ticks {@code r} blocks out from {@code at} on every side. */
    static boolean ticks(ServerLevel end, Vec3 at, int r) {
        for (int i = 0; i < 8; i++)
            if (!end.isPositionEntityTicking(BlockPos.containing(at.x + Math.cos(i * Math.PI / 4) * r, at.y, at.z + Math.sin(i * Math.PI / 4) * r))) return false;
        return true;
    }

    /** One who hangs in the air, in Creative, on a server that shows and runs as much land as a player's own game does (the smoke server's 4 chunks are no sky). */
    static Flyer player(MinecraftServer server, ServerLevel end, String name) {
        server.getPlayerList().setViewDistance(10);
        server.getPlayerList().setSimulationDistance(10);
        var sees = new ClientInformation("en_us", 12, net.minecraft.world.entity.player.ChatVisiblity.FULL, true, 0, net.minecraft.world.entity.player.Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new CommonListenerCookie(new GameProfile(UUID.randomUUID(), name), 0, sees, false);
        ServerPlayer p = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        EmbeddedChannel wire = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, p, cookie);
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.setNoGravity(true);
        return new Flyer(p, wire);
    }

    static void start(MinecraftServer server, Runnable passed) {
        SkyWatch w = new SkyWatch(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> w.tick());
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            if (e.getEntity() instanceof Mob m && w.seen.containsKey(m)) w.deaths.put(m, e.getSource().getMsgId() + (e.getSource().getEntity() == null ? "" : " by " + e.getSource().getEntity().getType().toShortString()));
        });
        server.tickRateManager().requestGameToSprint(w.order.size() * (STAY + LOAD) * 2 + 1000);
    }

    /** A place in the open air beside an island of each sky biome, the nearest to the origin on a coarse look. */
    static Map<SkyLayout.Biome, Vec3> spots(ServerLevel end) {
        Map<SkyLayout.Biome, Vec3> spots = new TreeMap<>();
        var l = EndLattice.forSeed(end.getSeed());
        SkyLayout.Params p = SkyConfig.layout();
        Set<SkyLayout.Biome> missing = EnumSet.allOf(SkyLayout.Biome.class);
        for (int r = 1; r < 10 && !missing.isEmpty(); r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    double x = i * 512, z = j * 512;
                    SkyMoult.Moult m = SkyMoult.at(l, p, x, z, 512);
                    if (m != null && missing.remove(SkyLayout.Biome.MOULT)) spots.put(SkyLayout.Biome.MOULT, new Vec3(m.seats().get(0)[0], m.seats().get(0)[1] + 8, m.seats().get(0)[2]));
                    for (int[] s : SkyLayout.landmarks(l, p, x, z, 256)) {
                        SkyLayout.Biome b = SkyLayout.biomeAt(l, p, s[0], s[1], s[2]);
                        if (missing.remove(b)) spots.put(b, new Vec3(s[0] + s[3] + 6, s[1] + 6, s[2]));
                    }
                }
        return spots;
    }

    private void next() {
        spot++;
        at = -LOAD;
        looks = fishLooks = fishNear = held = 0;
        way = 0;
        for (var c : land) end.getChunkSource().removeRegionTicket(RING_LAND, c, 0, c);
        land.clear();
        kinds.clear();
        left.clear();
        seen.clear();
        deaths.clear();
        if (spot >= order.size()) return;
        Vec3 s = spots.get(order.get(spot));
        flyer.goTo(end, s);
    }

    private void tick() {
        if (over) return;
        flyer.tick();
        if (FLY > 0 && !fly()) {
            if (at >= 0) held++;
            return;
        }
        if (at == 0 && !ticks(end, watcher.position(), 120)) return; // until the air round the watcher ticks
        if (at == 0) began = System.nanoTime();
        if (++at < 0 || at % LOOK != 0) return;
        look();
        if (at < STAY) return;
        tell();
        next();
        if (spot >= order.size()) finish();
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> RING_LAND =
            net.minecraft.server.level.TicketType.create("endoverhaul_skywatch", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
    /** The ring's chunks, kept made but not running, so that a flier never waits for land once round. */
    private final Set<net.minecraft.world.level.ChunkPos> land = new java.util.HashSet<>();

    /** On along the ring, its first point the biome's spot; false while the land ahead is not there yet. */
    private boolean fly() {
        Vec3 s = spots.get(order.get(spot));
        double next = way + FLY / RING;
        Vec3 to = new Vec3(s.x - RING + Math.cos(next) * RING, s.y, s.z + Math.sin(next) * RING);
        var here = new net.minecraft.world.level.ChunkPos(BlockPos.containing(to));
        for (int i = -10; i <= 10; i++)
            for (int j = -10; j <= 10; j++) {
                var c = new net.minecraft.world.level.ChunkPos(here.x + i, here.z + j);
                if (land.add(c)) end.getChunkSource().addRegionTicket(RING_LAND, c, 0, c);
            }
        if (!ticks(end, to, 90)) return false;
        way = next;
        watcher.setPos(to.x, to.y, to.z);
        watcher.connection.resetPosition();
        end.getChunkSource().move(watcher);
        return true;
    }

    private void look() {
        looks++;
        int fish = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.skylife.Skyfish.class, watcher.getBoundingBox().inflate(NEAR), m -> m.isAlive() && m.distanceTo(watcher) < NEAR).size();
        fishNear += fish;
        if (fish > 0) fishLooks++;
        Map<String, Integer> now = new HashMap<>();
        for (Mob m : end.getEntitiesOfClass(Mob.class, new AABB(watcher.blockPosition()).inflate(SIGHT, 96, SIGHT), m -> m.isAlive() && SkyHold.inSky(end, m.position()))) {
            String id = EntityType.getKey(m.getType()).getPath();
            Kind k = kinds.computeIfAbsent(id, x -> new Kind());
            if (k.first < 0) k.first = at;
            if (seen.put(m, id) == null) k.total++;
            now.merge(id, 1, Integer::sum);
            k.nearest = Math.min(k.nearest, (int) m.distanceTo(watcher));
            k.doing.merge(doing(m), 1, Integer::sum);
        }
        now.forEach((id, n) -> {
            Kind k = kinds.get(id);
            k.about++;
            k.sum += n;
            k.most = Math.max(k.most, n);
        });
        for (var it = seen.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Mob m = e.getKey();
            if (m.isAlive() && !m.isRemoved()) continue;
            left.merge(e.getValue() + " " + (m.isDeadOrDying() ? "died of " + deaths.get(m) : m.getRemovalReason() + (io.github.rowena151.endoverhaul.entity.InSight.of(m) ? " in plain sight" : m.distanceTo(watcher) < 100 ? " near by, unseen" : " far off")), 1, Integer::sum);
            it.remove();
        }
    }

    private static String doing(Mob m) {
        if (m instanceof SkyDragon d) return d.mode() < MODES.length ? MODES[d.mode()] : "mode " + d.mode();
        if (m instanceof io.github.rowena151.endoverhaul.skylife.Skyfish f && (f.shelter() != null || f.atBow())) return f.atBow() ? "at a Lith's bow" : "hides under a giant";
        if (m instanceof io.github.rowena151.endoverhaul.onlooker.Onlooker o && o.lookTarget() instanceof Mob seen) return "eyes " + EntityType.getKey(seen.getType()).getPath();
        if (m instanceof io.github.rowena151.endoverhaul.entity.Wyrm w && w.free() && !m.level().getEntitiesOfClass(io.github.rowena151.endoverhaul.elder.ElderWyrm.class, m.getBoundingBox().inflate(14)).isEmpty()) return "beside the elder";
        String goals = m.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).filter(s -> !s.isEmpty()).sorted().collect(Collectors.joining("+"));
        String pose = m.getPose() == Pose.STANDING ? "" : m.getPose().name().toLowerCase(java.util.Locale.ROOT) + " ";
        return pose + (goals.isEmpty() ? moved(m) ? "moves" : "still" : goals);
    }

    /** Where each was when last looked at: some (Rasps, Liths) go without a speed of their own. */
    private static final java.util.Map<Mob, Vec3> WAS = new java.util.WeakHashMap<>();

    private static boolean moved(Mob m) {
        Vec3 was = WAS.put(m, m.position());
        return m.getDeltaMovement().length() > 0.03 || was != null && was.distanceToSqr(m.position()) > 0.04;
    }

    private void tell() {
        SkyLayout.Biome b = order.get(spot);
        BlockPos p = watcher.blockPosition();
        kinds.forEach((id, k) -> EndOverhaul.LOGGER.info("SKYWATCH {} {}: first after {} ticks, {}% of the time, {} on average, {} at most, {} in all, nearest {} blocks; {}", b, id, k.first, 100 * k.about / looks,
                String.format("%.1f", k.sum / (double) looks), k.most, k.total, k.nearest, k.doing));
        var home = SkyHomes.veilwing(end, p.getX(), p.getZ());
        EndOverhaul.LOGGER.info("SKYWATCH {} at {}: left by {}; the Veilwing's nest {}; {} ms a tick", b, p.toShortString(), left,
                nestOff(home.key, p), String.format("%.1f", (System.nanoTime() - began) / 1e6 / STAY));
        int all = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.skylife.Skyfish.class, new AABB(watcher.blockPosition()).inflate(400), Mob::isAlive).size();
        EndOverhaul.LOGGER.info("SKYWATCH FISH {}: within {} blocks {}% of the time, {} on average; {} alive in all at the end; held up {} ticks", b, NEAR,
                100 * fishLooks / looks, String.format("%.1f", fishNear / (double) looks), all, held);
        if (FLY > 0) return; // who lives there is for the one who stays to say
        elder(b);
        for (String id : List.of("sky_dragon", "wyrm")) if (!kinds.containsKey(id)) wrong.add("no " + id + " in " + b);
    }

    /** Why an Elder Wyrm does or does not come here. */
    private void elder(SkyLayout.Biome b) {
        var k = io.github.rowena151.endoverhaul.skylife.SkyDragonkind.ELDER;
        if (k.cap(b) <= 0) return;
        boolean about = kinds.containsKey("elder_wyrm");
        var h = SkyHomes.elderAbove(end, watcher.getX(), watcher.getZ());
        int fit = 0, came = 0;
        for (int i = 0; i < 200; i++) {
            double a = i * 2.399963, d = 32 + i % 49;
            if (io.github.rowena151.endoverhaul.skylife.SkySpawner.fits(end, k, watcher.position().add(Math.cos(a) * d, i % 24 - 12, Math.sin(a) * d)) != null) fit++;
        }
        for (int i = 0; i < 10; i++) came += io.github.rowena151.endoverhaul.skylife.SkySpawner.trySpawnNear(end, k, watcher).size();
        if (came == 0 && !about) wrong.add("no Elder Wyrm will come to " + b);
        var out = io.github.rowena151.endoverhaul.home.Homes.get(end).out(end, h, 0);
        EndOverhaul.LOGGER.info("SKYWATCH {} Elder Wyrm: {} of 200 spots fit, {} came in 10 tries; home {} lived in {}, out: {}", b, fit, came, h.key, io.github.rowena151.endoverhaul.home.Homes.get(end).lived(h, end.getGameTime()), out);
    }

    private String nestOff(String key, BlockPos p) {
        BlockPos nest = SkyHomes.whereabouts(end, key);
        return nest == null ? "is nowhere" : "is " + (int) Math.hypot(nest.getX() - p.getX(), nest.getZ() - p.getZ()) + " blocks off";
    }

    private void finish() {
        over = true;
        for (SkyLayout.Biome b : SkyLayout.Biome.values()) if (order.size() == spots.size() && !spots.containsKey(b)) wrong.add("found no " + b);
        if (wrong.isEmpty()) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: skywatch");
        } else EndOverhaul.LOGGER.error("SMOKE FAIL: skywatch: {}", wrong);
        server.halt(false);
    }
}
