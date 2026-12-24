package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Whom does a player meet on the End's surface, and what are they doing? {@code ./gradlew runSmokeTest -PsmokeOnly=surfacewatch}
 * (about six minutes; {@code -PsmokeJvmArgs=-Dendoverhaul.zones=GROVE,FEN} for only some biomes): a survival player who takes no harm walks
 * and stands three minutes of game time round spots in every surface biome, alive and quiet, on a server that runs as fast as it can.
 * SURFACEWATCH lines tell for each kind on how many walks it was met, how soon and how many; what share of the time it did what (its
 * running goals); who hit the player and who killed whom. It measures and never fails.
 */
final class SurfaceWatch {
    private static final int VISITS = Integer.getInteger("endoverhaul.visits", 2), STAY = 3600, STEP = 10, LOAD = 200;
    /** How far off one still counts as met, if nothing hides it. */
    private static final double SIGHT = 40, RADIUS = 44, WALK = 4.3 / 20;

    private record Spot(String zone, int x, int z) {}

    private static final class Tally {
        int walks, seen;
        final List<Integer> soon = new ArrayList<>();
    }

    private final MinecraftServer server;
    private final ServerLevel end;
    private final EmbeddedChannel wire;
    private final ServerPlayer walker;
    private final Runnable passed;
    private final List<Spot> spots = new ArrayList<>();
    private final Map<String, Integer> walks = new TreeMap<>();
    private final Map<String, Map<String, Tally>> met = new TreeMap<>();
    /** What each kind did, in looks. */
    private final Map<String, Map<String, Integer>> does = new TreeMap<>();
    private final Map<String, Integer> looks = new HashMap<>(), events = new TreeMap<>();
    /** By pair: looks at one with the other in range and in sight, in range behind something, and at the meeting itself. */
    private final Map<String, int[]> meetings = new TreeMap<>();
    private final Map<String, Set<Mob>> seen = new HashMap<>();
    private final Map<String, Integer> first = new HashMap<>();
    private int spot = -1, at;
    /** Ticks walked: some of the time the player stands and looks about. */
    private int walked;
    private boolean over;

    private SurfaceWatch(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        var l = EndLattice.forSeed(end.getSeed());
        ((net.minecraft.world.level.storage.ServerLevelData) server.getWorldData().overworldData()).setGameTime(24000L * 8);
        Set<String> only = Set.of(System.getProperty("endoverhaul.zones", "").split(","));
        for (var zone : EndZones.Zone.values()) {
            if (!only.contains("") && !only.contains(zone.name())) continue;
            find(l, zone, true);
            find(l, zone, false);
        }
        var sees = new net.minecraft.server.level.ClientInformation("en_us", 12, net.minecraft.world.entity.player.ChatVisiblity.FULL, true, 0,
                net.minecraft.world.entity.player.Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new net.minecraft.server.network.CommonListenerCookie(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "surface_watcher"), 0, sees, false);
        walker = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        wire = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, walker, cookie);
        server.getPlayerList().setViewDistance(8); // the smoke server sees only 4 chunks
        server.getPlayerList().setSimulationDistance(8);
        walker.setGameMode(GameType.SURVIVAL);
        walker.setNoGravity(true);
        NeoForge.EVENT_BUS.addListener(this::hurt);
        NeoForge.EVENT_BUS.addListener(this::died);
        next();
    }

    static void start(MinecraftServer server, Runnable passed) {
        SurfaceWatch w = new SurfaceWatch(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> w.tick());
        server.tickRateManager().requestGameToSprint(w.spots.size() * (STAY + LOAD) + 2000);
    }

    /** The nearest patches of {@code zone} that are mostly land, well apart, where dragons give life ({@code alive}) or none does. */
    private void find(ClusterLattice l, EndZones.Zone zone, boolean alive) {
        List<Spot> here = new ArrayList<>();
        for (int r = 256; r <= 14000 && here.size() < VISITS; r += 96) {
            int n = (int) (2 * Math.PI * r / 96);
            for (int k = 0; k < n && here.size() < VISITS; k++) {
                double a = k * 2 * Math.PI / n;
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                if (EndBiomes.zone(l, x, z) != zone || here.stream().anyMatch(s -> Math.hypot(s.x() - x, s.z() - z) < 500)) continue;
                double life = Domains.life(end, x, z);
                if (alive ? life < 0.4 : life > 0.02) continue;
                int land = 0;
                for (int i = 0; i < 8; i++)
                    if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x + (int) (Math.cos(i * Math.PI / 4) * RADIUS), z + (int) (Math.sin(i * Math.PI / 4) * RADIUS), new double[1]) > 0) land++;
                if (land >= (zone == EndZones.Zone.RIBBON ? 0 : 5)) here.add(new Spot(zone.name() + (alive ? " alive" : " quiet"), x, z));
            }
        }
        spots.addAll(here);
    }

    private static String name(LivingEntity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + (e.isBaby() ? " (young)" : "");
    }

    private void hurt(LivingIncomingDamageEvent e) {
        if (over) return;
        if (e.getEntity() == walker) {
            events.merge("player hit by " + (e.getSource().getEntity() instanceof LivingEntity by ? name(by) : e.getSource().getMsgId()), 1, Integer::sum);
            e.setCanceled(true);
        } else if (e.getSource().getEntity() instanceof LivingEntity by && by != walker) events.merge(name(by) + " hits " + name(e.getEntity()), 1, Integer::sum);
    }

    private void died(LivingDeathEvent e) {
        if (!over && e.getEntity().level() == end) {
            events.merge("died: " + name(e.getEntity()) + " by " + (e.getSource().getEntity() instanceof LivingEntity by ? name(by) : e.getSource().getMsgId()), 1, Integer::sum);
            if (e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL))
                EndOverhaul.LOGGER.info("SURFACEWATCH fell {} blocks to its death, {} ticks old: {} at {}", Math.round(e.getEntity().fallDistance), e.getEntity().tickCount, name(e.getEntity()), e.getEntity().blockPosition().toShortString());
        }
    }

    private void next() {
        spot++;
        at = -LOAD;
        walked = 0;
        seen.clear();
        first.clear();
        if (spot < spots.size()) stand(true);
    }

    /** Where the walk has come to: round the spot, on the ground where there is any. */
    private void stand(boolean fresh) {
        var s = spots.get(spot);
        double a = walked * WALK / RADIUS, x = s.x() + Math.cos(a) * RADIUS, z = s.z() + Math.sin(a) * RADIUS;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        end.getChunk(bx >> 4, bz >> 4);
        int y = io.github.rowena151.endoverhaul.brewer.WildBrewerSpawner.floor(end, bx, bz);
        if (y < 20) y = fresh ? 60 : Math.max(60, walker.getBlockY());
        float yaw = (float) Math.toDegrees(a);
        if (fresh) {
            walker.teleportTo(end, x, y, z, yaw, 0);
            walker.hasChangedDimension();
        } else walker.absMoveTo(x, y, z, yaw, 0);
        end.getChunkSource().move(walker);
    }

    private void tick() {
        if (over) return;
        wire.releaseOutbound(); // no client reads them
        walker.doTick();
        walker.connection.chunkSender.onChunkBatchReceivedByClient(64);
        if (spot >= spots.size()) {
            finish();
            return;
        }
        at++;
        if (at > 0 && at % 1200 < 800) walked++;
        if (at % 2 == 0) stand(false);
        if (at <= 0 || at % STEP != 0) return;
        if (at % 200 == 0) {
            walker.getFoodData().setFoodLevel(20);
            walker.removeAllEffects(); // a levitation or a darkness would last
        }
        var about = end.getEntitiesOfClass(Mob.class, new AABB(walker.blockPosition()).inflate(48), Mob::isAlive);
        for (Mob m : about) {
            String kind = name(m);
            look(m, kind);
            if (m instanceof PathfinderMob p) for (var r : Encounters.rows()) if (r.who() == m.getType())
                for (Mob o : about) if (o.getType() == r.whom() && o.distanceToSqr(m) < r.range() * r.range() && r.when().test(p, o)) {
                    meetings.computeIfAbsent(r.name(), k -> new int[3])[m.hasLineOfSight(o) ? 0 : 1]++;
                    if (Encounters.at(p, r.name())) meetings.get(r.name())[2]++;
                    break;
                }
            if (m.distanceTo(walker) > SIGHT || !walker.hasLineOfSight(m)) continue;
            seen.computeIfAbsent(kind, k -> new HashSet<>()).add(m);
            first.putIfAbsent(kind, at);
        }
        if (at < STAY) return;
        String zone = spots.get(spot).zone();
        walks.merge(zone, 1, Integer::sum);
        for (var e : seen.entrySet()) {
            Tally t = met.computeIfAbsent(zone, k -> new TreeMap<>()).computeIfAbsent(e.getKey(), k -> new Tally());
            t.walks++;
            t.seen += e.getValue().size();
            t.soon.add(first.get(e.getKey()));
        }
        EndOverhaul.LOGGER.info("SURFACEWATCH walk {} {},{}: {}", zone, spots.get(spot).x(), spots.get(spot).z(),
                seen.entrySet().stream().map(e -> e.getKey() + " " + e.getValue().size() + "@" + first.get(e.getKey()) / 20 + "s").collect(Collectors.joining(", ")));
        next();
    }

    private void look(Mob m, String kind) {
        looks.merge(kind, 1, Integer::sum);
        Set<String> now = new HashSet<>();
        for (var g : m.goalSelector.getAvailableGoals()) if (g.isRunning()) {
            String n = g.getGoal().getClass().getSimpleName();
            if (n.equals("Meet") && m instanceof PathfinderMob p)
                for (var r : Encounters.rows()) if (Encounters.at(p, r.name())) n = "Meet:" + r.name();
            now.add(n);
        }
        if (now.isEmpty()) now.add("(nothing)");
        if (m.getTarget() == walker) now.add("[after the player]");
        else if (m.getTarget() != null) now.add("[after " + name(m.getTarget()) + "]");
        if (m.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING) now.add("[asleep]");
        if (m.getDeltaMovement().horizontalDistanceSqr() > 0.0004) now.add("[moving]");
        var d = does.computeIfAbsent(kind, k -> new TreeMap<>());
        for (String n : now) d.merge(n, 1, Integer::sum);
    }

    private void finish() {
        over = true;
        for (var z : met.entrySet()) {
            int n = walks.get(z.getKey());
            EndOverhaul.LOGGER.info("SURFACEWATCH {} ({} walks): {}", z.getKey(), n, z.getValue().entrySet().stream()
                    .sorted((a, b) -> b.getValue().walks - a.getValue().walks)
                    .map(e -> String.format(Locale.ROOT, "%s %d/%d x%.1f %ds", e.getKey(), e.getValue().walks, n, e.getValue().seen / (double) e.getValue().walks,
                            (int) e.getValue().soon.stream().mapToInt(i -> i).average().orElse(0) / 20)).collect(Collectors.joining(", ")));
        }
        for (var d : does.entrySet()) {
            int n = looks.get(d.getKey());
            EndOverhaul.LOGGER.info("SURFACEWATCH does {} ({} looks): {}", d.getKey(), n, d.getValue().entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue())
                    .map(e -> String.format(Locale.ROOT, "%s %.1f%%", e.getKey(), 100.0 * e.getValue() / n)).collect(Collectors.joining(", ")));
        }
        meetings.forEach((k, v) -> EndOverhaul.LOGGER.info("SURFACEWATCH meeting {}: near and in sight in {} looks, near but hidden in {}, at it in {}", k, v[0], v[1], v[2]));
        events.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).forEach(e -> EndOverhaul.LOGGER.info("SURFACEWATCH {}: {}", e.getKey(), e.getValue()));
        passed.run();
        EndOverhaul.LOGGER.info("SMOKE PASS: surfacewatch");
        server.halt(false);
    }
}
