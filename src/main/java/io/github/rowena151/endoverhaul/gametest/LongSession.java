package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialRun;
import io.github.rowena151.endoverhaul.entity.StrandedEntities;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import io.github.rowena151.endoverhaul.mixin.ChunkMapHoldersInvoker;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Hours of play in one go: {@code ./gradlew runSmokeTest -PsmokeOnly=longsession} (add {@code -PwithC2me};
 * {@code -PsmokeJvmArgs=-Dendoverhaul.laps=N}). A player goes round and round: a while at home in the first domain, a
 * dragon fought and killed, a trial dungeon, storm and stars, a flight over fresh land, wells and wild nests on foot,
 * and the Overworld. After each lap, back at home, it logs what a tick costs there, the creatures and chunks loaded, the
 * heap, and at the end every class, list and map that kept growing. Fails if chunks, heap or ticks run away.
 */
final class LongSession {
    private static final int LAPS = Integer.getInteger("endoverhaul.laps", 10), SETTLE = 1200, COUNTED = 1200;

    private record Stop(String name, int ticks, Runnable arrive, IntConsumer each) {}

    private record Tally(double ms, double worst, long heap, long chunks, int stranded, Map<String, Integer> creatures, Map<String, Long> classes, Map<String, Long> piles, long playerData) {}

    private final MinecraftServer server;
    private final ServerLevel end;
    private final FakeGuest guest;
    private final ServerPlayer p;
    private final Runnable passed;
    private final Cluster home;
    private final int e;
    private final BlockPos[] cores;
    private final List<Stop> stops = new ArrayList<>();
    private final List<Tally> tallies = new ArrayList<>();
    private final Map<String, long[]> costs = new TreeMap<>();
    private Vec3 spot = Vec3.ZERO;
    private int lap, stop = -1, at, stalled, trials, slain, killed;
    private long began, spent, most;
    private boolean over;

    private LongSession(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        var l = EndLattice.get(server);
        e = l.settings().endScale();
        home = l.cluster(0, 0);
        List<BlockPos> found = new ArrayList<>();
        for (var s : WildDungeonSites.near(l, home.centerX() * e, home.centerZ() * e, 16_000)) {
            if (found.size() >= 4) break;
            for (var room : TrialHallsPiece.in(end, s.chunkX(), s.chunkZ())) if (room.core() != null) found.add(room.core());
        }
        cores = found.toArray(BlockPos[]::new);
        guest = new FakeGuest(server, end, "long_player", GameType.SURVIVAL);
        p = guest.player;
        stops.add(new Stop("home", SETTLE + COUNTED, () -> stand(home.centerX() * e + 90, home.centerZ() * e + 40), t -> {}));
        stops.add(new Stop("dragon", 5000, this::dragonComes, this::dragonFight));
        stops.add(new Stop("trial", 5000, this::trialStarts, this::trialFight));
        stops.add(new Stop("storm and stars", 3000, () -> {
            stand(home.centerX() * e - 80, home.centerZ() * e + 60);
            command("endoverhaul weather here dragon_storm 120");
            command("endoverhaul starfall start 100");
        }, t -> {
            if (t % 60 == 0) command("endoverhaul starfall star");
        }));
        stops.add(new Stop("flight", 2500, () -> {}, t -> {
            // a new strip of land each lap, on the ground, up in the sky and down in the deep by turns
            double[] high = {150, 330, 20};
            spot = new Vec3(6000 + t * 1.4, high[lap % 3], 9000 + lap * 700);
        }));
        stops.add(new Stop("wells and nests", 6000, () -> {}, t -> {
            if (t % 1000 == 0) wander(t / 1000);
            if (t % 40 == 0) strike(12, 6);
        }));
        stops.add(new Stop("Overworld", 800, () -> {
            spot = new Vec3(500, 160, 500);
            go(server.overworld());
        }, t -> {}));
    }

    static void start(MinecraftServer server, Runnable passed) {
        LongSession s = new LongSession(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre ev) -> s.began = System.nanoTime());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post ev) -> s.tick(System.nanoTime() - s.began));
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent ev) -> {
            if (ev.getEntity() == s.p) {
                ev.setCanceled(true);
                s.p.setHealth(s.p.getMaxHealth());
            } else s.killed++;
        });
        int all = 0;
        for (Stop x : s.stops) all += x.ticks + 200;
        EndOverhaul.LOGGER.info("LONGRUN {} laps of {} ticks each, {} trial dungeons", LAPS, all, s.cores.length);
        s.next();
    }

    // ---- the round ----

    private void tick(long took) {
        if (over) return;
        if (stop >= 0 && stops.get(stop).name.equals("Overworld") != (p.level() == server.overworld())) {
            finish("the player is not where they should be: " + p.level().dimension().location());
            return;
        }
        guest.put(spot.x, spot.y, spot.z);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.setAirSupply(p.getMaxAirSupply());
        guest.tick();
        if (!p.serverLevel().isPositionEntityTicking(p.blockPosition())) {
            if (++stalled > 200_000) finish("no land came up at " + p.blockPosition());
            return;
        }
        stalled = 0;
        Stop s = stops.get(stop);
        long[] c = costs.computeIfAbsent(s.name, k -> new long[LAPS + 1]);
        c[lap] += took;
        if (stop == 0 && at >= SETTLE) {
            spent += took;
            most = Math.max(most, took);
        }
        s.each.accept(at);
        if (++at < s.ticks) return;
        if (stop == 0) {
            tally();
            if (over) return;
            if (lap == LAPS) {
                verdict();
                return;
            }
        }
        next();
    }

    private void next() {
        at = 0;
        if (++stop == stops.size()) {
            stop = 0;
            lap++;
        }
        spent = most = 0;
        stops.get(stop).arrive.run();
        if (stop == 0) go(end);
        server.tickRateManager().requestGameToSprint(1_000_000); // as fast as it can, also while it waits for land
    }

    private void go(ServerLevel to) {
        p.teleportTo(to, spot.x, spot.y, spot.z, 0, 0);
        p.hasChangedDimension();
    }

    private void stand(int x, int z) {
        end.getChunk(x >> 4, z >> 4);
        spot = new Vec3(x + 0.5, Math.max(40, end.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z)), z + 0.5);
    }

    private void command(String c) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(end).withPosition(p.position()).withSuppressedOutput(), c);
    }

    private void strike(double reach, float damage) {
        for (LivingEntity m : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), m -> m instanceof Enemy && m.isAlive()))
            m.hurt(p.damageSources().playerAttack(p), damage);
    }

    private void dragonComes() {
        int[] perch = DragonArena.perch(home, e, EndOverhaulConfig.perchOffset());
        command("endoverhaul domain set 0 0 active");
        stand(perch[0] + 24, perch[1] + 10);
        command("endoverhaul dragon 0 0 spawn");
    }

    private void dragonFight(int t) {
        var d = ClusterFights.find(end, home.cell());
        if (t % 200 == 100 && t < 4000 && d == null) command("endoverhaul dragon 0 0 spawn");
        if (d == null) return;
        if (t % 40 == 0 && t < 4000) d.hurt(p.damageSources().playerAttack(p), 3);
        if (t == 4000) {
            slain++;
            d.kill();
        }
        if (t % 40 == 20) strike(10, 8);
    }

    private TrialCoreBlockEntity core() {
        BlockPos c = cores[lap % cores.length];
        return end.getBlockEntity(c) instanceof TrialCoreBlockEntity be ? be : null;
    }

    private void trialStarts() {
        BlockPos c = cores[lap % cores.length];
        end.getChunk(c.getX() >> 4, c.getZ() >> 4);
        spot = Vec3.atBottomCenterOf(c.offset(3, 1, 0));
    }

    private void trialFight(int t) {
        var be = core();
        if (be == null) return;
        if (t % 400 == 20 && t < 3500 && be.run().phase() != TrialRun.Phase.ACTIVE) {
            be.run().restore(TrialRun.Phase.IDLE, 0, 0, 0, 0, false, java.util.Set.of(), Map.of());
            if (be.tryStart(p, ItemStack.EMPTY)) trials++;
        }
        if (t % 30 == 0) for (Entity m : be.liveMobs()) m.hurt(p.damageSources().playerAttack(p), 8);
    }

    private void wander(int leg) {
        var l = EndLattice.wells(end.getSeed()).near(home.centerX() * e, home.centerZ() * e, 6000);
        var nest = WildDragonGameTests.someWildNest(EndLattice.get(server));
        if (leg % 3 == 2 && nest != null) stand(nest.centerX() * e + 40, nest.centerZ() * e);
        else if (!l.isEmpty()) {
            var s = l.get((lap * 2 + leg) % Math.min(6, l.size()));
            stand(s.x() + 10, s.z() + 10);
        }
    }

    // ---- what is left after each ----

    private void tally() {
        Map<String, Integer> creatures = new TreeMap<>();
        for (ServerLevel l : server.getAllLevels()) for (Entity x : l.getAllEntities()) creatures.merge(x.getType().toShortString(), 1, Integer::sum);
        long chunks = 0;
        for (ServerLevel l : server.getAllLevels()) {
            var map = (ChunkMapHoldersInvoker) l.getChunkSource().chunkMap;
            for (var h : map.endoverhaul$getChunks()) chunks++;
            chunks += map.endoverhaul$pendingUnloads().size();
        }
        Map<String, Long> classes = Piles.classes();
        Runtime r = Runtime.getRuntime();
        long heap = r.totalMemory() - r.freeMemory() >> 20, data = p.saveWithoutId(new CompoundTag()).sizeInBytes();
        var y = new Tally(spent / 1e6 / COUNTED, most / 1e6, heap, chunks, StrandedEntities.stranded(end).size(), creatures, classes, Piles.count(server), data);
        tallies.add(y);
        EndOverhaul.LOGGER.info("LONGRUN lap {}: at home {} ms a tick (worst {}), heap {} MB, {} chunks, {} creatures and things and {} more in no loaded chunk, player data {} bytes; {} trials, {} dragons and {} others dead so far; ms a tick by stop {}", lap,
                String.format("%.2f", y.ms), String.format("%.0f", y.worst), heap, chunks, creatures.values().stream().mapToInt(i -> i).sum(), y.stranded, data, trials, slain, killed, byStop());
        EndOverhaul.LOGGER.info("LONGRUN lap {} loaded: {}", lap, creatures);
    }

    private Map<String, String> byStop() {
        Map<String, String> out = new TreeMap<>();
        for (Stop s : stops) {
            long[] c = costs.get(s.name);
            int of = s == stops.get(0) ? lap : lap - 1;
            if (c != null && of >= 0) out.put(s.name, String.format("%.1f", c[of] / 1e6 / s.ticks));
        }
        return out;
    }

    private void verdict() {
        // the first laps still fill caches and load classes
        int from = Math.min(3, tallies.size() - 2);
        Tally a = tallies.get(from), b = tallies.getLast();
        var counted = tallies.subList(from, tallies.size());
        Piles.logGrown("LONGRUN", "creatures", counted.stream().map(y -> widen(y.creatures)).toList());
        Piles.logGrown("LONGRUN", "piles", counted.stream().map(Tally::piles).toList());
        Piles.logGrown("LONGRUN", "kilobytes of classes", counted.stream().map(Tally::classes).toList());
        String wrong = null;
        if (b.chunks > a.chunks * 1.3 + 200) wrong = "chunks pile up: " + a.chunks + " to " + b.chunks;
        else if (b.stranded > a.stranded + 300) wrong = "creatures whose land is gone pile up: " + a.stranded + " to " + b.stranded;
        else if (b.heap > a.heap * 1.3 + 100) wrong = "memory grows: " + a.heap + " to " + b.heap + " MB";
        else if (Math.min(b.ms, tallies.get(tallies.size() - 2).ms) > a.ms * 1.5 + 2) wrong = "ticks get slower: " + a.ms + " to " + b.ms + " ms";
        finish(wrong);
    }

    private static Map<String, Long> widen(Map<String, Integer> m) {
        Map<String, Long> out = new HashMap<>();
        m.forEach((k, v) -> out.put(k, (long) v));
        return out;
    }

    private void finish(String wrong) {
        over = true;
        if (wrong == null) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: longsession: {} laps, {} trials, {} dragons", LAPS, trials, slain);
        } else EndOverhaul.LOGGER.error("SMOKE FAIL: longsession: {}", wrong);
        server.halt(false);
    }
}
