package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.gametest.HangingWatersSmoke;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dev: {@code ENDOVERHAUL_TOUR_ONLY=perf} hovers for a while in a domain, looks round there ({@code perf-look}), stands by its dragon in a Dragon Storm, in the sky
 * layer, before all the dragons and Wyrms at once ({@code perf-beasts}), beside a crowd of every smaller creature ({@code perf-crowd}) and at a Hanging Waters lake ({@code perf-storm}: only there), then flies out over fresh land, logging the server's mean and worst tick, the
 * client's frames and what is loaded for each ({@code TOUR PERF} lines). Run it with
 * {@code -PtourJvmArgs=-XX:StartFlightRecording=...} for where the time goes, and a small {@code -PtourSize} so that
 * software rendering does not drown the client's own work.
 */
final class PerfTour {
    private PerfTour() {}

    /** Ticks to let a place load and settle, then to measure it. */
    private static final int SETTLE = 400, MEASURE = 400, ROUNDS = 6;
    private static final int TRIPS = 9;

    private static MinecraftServer server;
    private static long frames, frames0, nanos0;
    private static String what;
    private static List<String> only;

    static void stops(MinecraftServer srv, ClusterLattice l, Cluster c, String end, List<String> onlys, VisualPassTour.Sink sink) {
        server = srv;
        only = onlys;
        int e = l.settings().endScale();
        int cx = c.centerX() * e, cz = c.centerZ() * e;
        String cell = c.cell().i() + " " + c.cell().j() + " ";
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post ev) -> frames++);
        spot(sink, "domain", "in a domain", List.of("effect give @s minecraft:night_vision infinite 0 true",
                "effect give @s minecraft:resistance infinite 4 true"), () -> new double[] {cx + 2650, 110, cz - 1450, cx + 2600, 90, cz - 1400});
        spot(sink, "look", "looking round in a domain", List.of(), () -> new double[] {cx + 2650, 110, cz - 1450, cx + 2600, 90, cz - 1400}, () -> {
            // a player's head never rests, and what is in view is worked out again at every turn of it
            var p = server.getPlayerList().getPlayers().get(0);
            p.teleportTo(server.getLevel(Level.END), p.getX(), p.getY(), p.getZ(), p.getYRot() + 4, 15);
        });
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        spot(sink, "storm", "by the dragon in a Dragon Storm", List.of("time set 18000", "endoverhaul domain set " + cell + "active",
                        "endoverhaul weather " + cell + "dragon_storm 600", "endoverhaul dragon " + cell + "spawn"),
                () -> new double[] {perch[0] - 60, 130, perch[1] - 60, perch[0], 150, perch[1]});
        spot(sink, "sky", "in the sky layer", List.of("endoverhaul weather " + cell + "clear 1"), () -> SkyLayerTour.spot(server, "roost"));
        spot(sink, "skyfly", "gliding through the sky layer", List.of("endoverhaul weather " + cell + "clear 1"), () -> SkyLayerTour.spot(server, "roost"), () -> {
            // 1.5 blocks a tick, an easy glide: clouds and land have to keep up with the eye
            var p = server.getPlayerList().getPlayers().get(0);
            p.teleportTo(server.getLevel(Level.END), p.getX() + 1.5, p.getY(), p.getZ(), -90, 10);
        });
        if (!skipped("beasts")) {
            // every big body at once, held still in view: what drawing and posing them costs
            spot(sink, "beasts", "before the four dragons and the Wyrms in the sky", List.of("endoverhaul weather " + cell + "clear 1"), () -> SkyLayerTour.spot(server, "roost"), null, beasts());
        }
        if (!skipped("crowd")) {
            // every smaller creature at once, awake and in view: what their lives, moves, sounds and drawing cost
            int fx = perch[0] + 420, fz = perch[1];
            sink.add("perf-crowd-land", List.of("endoverhaul weather " + cell + "clear 1", end + "tp @s " + fx + " 110 " + fz), SETTLE, null);
            spot(sink, "crowd", "beside a crowd of every smaller creature", List.of(), () -> {
                crowd(fx, fz);
                int y = SkyGround.height(server.getLevel(Level.END), Heightmap.Types.MOTION_BLOCKING, fx, fz);
                return new double[] {fx - 30, y + 14, fz - 30, fx, y, fz};
            });
        }
        // solid ground of what gives the air its motes and flecks: the most the search for such blocks (BlockAir) can meet
        spot(sink, "air", "over blocks that give off motes", List.of("endoverhaul weather " + cell + "clear 1"), () -> new double[] {cx + 2650, 110, cz - 1450, cx + 2600, 90, cz - 1400}, null,
                List.of(end + "execute at @p run fill ~-16 ~-24 ~-16 ~15 ~-9 ~15 minecraft:amethyst_block", end + "execute at @p run fill ~-16 ~-40 ~-16 ~15 ~-25 ~15 endoverhaul:breathing_slate"));
        spot(sink, "waters", "at a Hanging Waters lake", List.of(), () -> {
            var k = HangingWatersSmoke.nearestCairn(l);
            return new double[] {k.x() + 30, k.floor() + 9, k.z() + 30, k.x(), k.floor() + 4, k.z()};
        });
        if (!skipped("fly")) sink.add("perf-fly", List.of(end + "tp @s " + (cx + 2650) + " 110 " + (cz - 1450) + " 30 25"), 600, () -> {
            start("flying over fresh land");
            ClientTour.eachTick(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                // 8 blocks a tick (about an elytra's top speed): a chunk every 2 ticks
                p.teleportTo(server.getLevel(Level.END), p.getX() + 8, 110, p.getZ(), 30, 25);
            });
        });
        if (!skipped("fly")) sink.add("perf-fly-done", List.of(), 5, PerfTour::report);
        if (only.contains("perf-long")) rounds(sink, c, end, cell, new int[] {cx, cz}, perch);
        if (only.contains("perf-trips")) trips(sink, l, end, cell, new int[] {cx, cz}, perch);
    }

    /** The worlds the client has been in on {@link #trips}. */
    private static final List<java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel>> WORLDS = new java.util.ArrayList<>();

    /**
     * {@code perf-trips} (only when asked for by name): {@link #TRIPS} times to the End and back to the Overworld, each time to another busy place, then how many of the
     * worlds the client left are still in memory ({@code TOUR TRIPS} lines), and a heap dump that tells who holds them if there is one left.
     */
    private static void trips(VisualPassTour.Sink sink, ClusterLattice l, String end, String cell, int[] mid, int[] perch) {
        for (int r = 0; r < TRIPS; r++) {
            int trip = r;
            sink.add("perf-trips-end-" + r, List.of("effect give @s minecraft:resistance infinite 4 true", "gamemode creative @s", "endoverhaul domain set " + cell + "active",
                    end + "tp @s " + (perch[0] - 60) + " 130 " + (perch[1] - 60) + " facing " + perch[0] + " 120 " + perch[1]), 160, PerfTour::hover);
            sink.add("perf-trips-place-" + r, trip % 3 == 0 ? List.of("endoverhaul weather " + cell + "dragon_storm 60", "endoverhaul dragon " + cell + "spawn", "endoverhaul starfall start 40") : List.of(), 300, () -> {
                WORLDS.add(new java.lang.ref.WeakReference<>(Minecraft.getInstance().level));
                var p = server.getPlayerList().getPlayers().get(0);
                if (trip % 3 == 1) {
                    double[] a = SkyLayerTour.spot(server, "roost");
                    p.teleportTo(server.getLevel(Level.END), a[0], a[1], a[2], 0, 0);
                } else if (trip % 3 == 2) {
                    var k = HangingWatersSmoke.nearestCairn(l);
                    p.teleportTo(server.getLevel(Level.END), k.x() + 30, k.floor() + 9, k.z() + 30, 135, 20);
                }
                hover();
                crowd(p.blockPosition().getX() + 12, p.blockPosition().getZ() + 12);
            });
            if (trip % 3 == 1) sink.add("perf-trips-ride-" + r, List.of(), 60, () -> { // up in the air on a Drifter: the wind past a rider
                ServerLevel there = server.getLevel(Level.END);
                var p = server.getPlayerList().getPlayers().get(0);
                Mob drifter = io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get().create(there);
                drifter.moveTo(p.getX(), p.getY() + 20, p.getZ(), 0, 0);
                there.addFreshEntity(drifter);
                p.startRiding(drifter, true);
            });
            sink.add("perf-trips-back-" + r, List.of("execute in minecraft:overworld run tp @s " + (500 + 40 * r) + " 150 500"), 120, PerfTour::hover);
            sink.add("perf-trips-count-" + r, List.of(), 5, () -> {
                WORLDS.add(new java.lang.ref.WeakReference<>(Minecraft.getInstance().level));
                System.gc();
                Runtime run = Runtime.getRuntime();
                long held = WORLDS.stream().filter(w -> w.get() != null).count();
                EndOverhaul.LOGGER.info("TOUR TRIPS {}: heap {} MB, {} of {} worlds in memory (one is the present one)", trip + 1, run.totalMemory() - run.freeMemory() >> 20, held, WORLDS.size());
                if (trip == TRIPS - 1 && held > 1) dump();
            });
        }
    }

    private static void dump() {
        try {
            var file = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("trips.hprof");
            java.nio.file.Files.deleteIfExists(file);
            java.lang.management.ManagementFactory.getPlatformMXBean(com.sun.management.HotSpotDiagnosticMXBean.class).dumpHeap(file.toString(), true);
            EndOverhaul.LOGGER.info("TOUR TRIPS heap dump: {}", file);
        } catch (java.io.IOException e) {
            EndOverhaul.LOGGER.warn("TOUR TRIPS no heap dump", e);
        }
    }

    /**
     * {@code perf-long} (only when asked for by name): {@link #ROUNDS} rounds of the dragon in its storm, a crowd, a flight over fresh land, the sky and
     * the Overworld, and after each, back in the same quiet place, what the client still holds ({@code TOUR LONG} lines): particles, heap, and at the end every
     * list, map and class that kept growing.
     */
    private static void rounds(VisualPassTour.Sink sink, Cluster c, String end, String cell, int[] mid, int[] perch) {
        List<java.util.Map<String, Long>> piles = new java.util.ArrayList<>(), classes = new java.util.ArrayList<>();
        for (int r = 0; r < ROUNDS; r++) {
            int round = r;
            sink.add("perf-long-dragon-" + r, List.of("effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:night_vision infinite 0 true", "gamemode creative @s",
                    "endoverhaul domain set " + cell + "active", "endoverhaul weather " + cell + "dragon_storm 60", end + "tp @s " + (perch[0] - 60) + " 130 " + (perch[1] - 60) + " facing " + perch[0] + " 120 " + perch[1],
                    "endoverhaul dragon " + cell + "spawn", "endoverhaul starfall start 40"), 700, PerfTour::hover);
            sink.add("perf-long-kill-" + r, List.of("endoverhaul dragon " + cell + "kill"), 500, null);
            sink.add("perf-long-crowd-" + r, List.of(end + "tp @s " + (perch[0] + 390) + " 120 " + (perch[1] - 30) + " -45 30"), 400, () -> {
                hover();
                crowd(perch[0] + 420, perch[1]);
            });
            sink.add("perf-long-fly-" + r, List.of("execute as @e[type=!player,distance=..200] run kill @s", end + "tp @s " + (mid[0] + 2650) + " 110 " + (mid[1] - 1450 - 900 * r) + " 30 25"), 700, () -> {
                hover();
                ClientTour.eachTick(() -> {
                    var p = server.getPlayerList().getPlayers().get(0);
                    p.teleportTo(server.getLevel(Level.END), p.getX() + 4, 110, p.getZ(), 30, 25);
                });
            });
            sink.add("perf-long-overworld-" + r, List.of("execute in minecraft:overworld run tp @s 500 150 500"), 200, PerfTour::hover);
            sink.add("perf-long-back-" + r, List.of(end + "tp @s " + (mid[0] + 2650) + " 110 " + (mid[1] - 1450)), 900, PerfTour::hover);
            sink.add("perf-long-count-" + r, List.of(), 5, () -> {
                piles.add(io.github.rowena151.endoverhaul.gametest.Piles.count(server));
                classes.add(io.github.rowena151.endoverhaul.gametest.Piles.classes());
                Runtime run = Runtime.getRuntime();
                Minecraft mc = Minecraft.getInstance();
                int there = 0;
                for (var x : mc.level.entitiesForRendering()) there++;
                EndOverhaul.LOGGER.info("TOUR LONG round {}: heap {} MB, {} particles, {} creatures and things on the client, sounds {}", round, run.totalMemory() - run.freeMemory() >> 20,
                        mc.particleEngine.countParticles(), there, mc.getSoundManager().getDebugString());
                if (round < ROUNDS - 1) return;
                io.github.rowena151.endoverhaul.gametest.Piles.logGrown("TOUR LONG", "piles", piles.subList(1, piles.size()));
                io.github.rowena151.endoverhaul.gametest.Piles.logGrown("TOUR LONG", "kilobytes of classes", classes.subList(1, classes.size()));
            });
        }
    }

    private static void hover() {
        var p = server.getPlayerList().getPlayers().get(0);
        p.getAbilities().flying = p.getAbilities().mayfly = true;
        p.onUpdateAbilities();
    }

    /** One place: go there and hover ({@code at}: x, y, z and the point to look at), let it settle, then measure. */
    private static void spot(VisualPassTour.Sink sink, String name, String label, List<String> commands, Supplier<double[]> at) {
        spot(sink, name, label, commands, at, null);
    }

    /** {@link #spot}, doing {@code moving} (null: nothing) every tick while it measures. */
    private static void spot(VisualPassTour.Sink sink, String name, String label, List<String> commands, Supplier<double[]> at, Runnable moving) {
        spot(sink, name, label, commands, at, moving, List.of());
    }

    /** {@link #spot}, running {@code there} once it has arrived. */
    private static void spot(VisualPassTour.Sink sink, String name, String label, List<String> commands, Supplier<double[]> at, Runnable moving, List<String> there) {
        if (skipped(name)) return;
        sink.add("perf-" + name + "-go", commands, SETTLE, () -> {
            // not a spectator: nothing spawns round one
            server.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            double[] a = at.get();
            double dx = a[3] - a[0], dy = a[4] - a[1], dz = a[5] - a[2];
            var p = server.getPlayerList().getPlayers().get(0);
            p.teleportTo(server.getLevel(Level.END), a[0], a[1], a[2], (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
            p.getAbilities().flying = p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
        });
        if (!there.isEmpty()) sink.add("perf-" + name + "-set", there, 60, null);
        sink.add("perf-" + name, List.of(), MEASURE, () -> {
            start(label);
            if (moving != null) ClientTour.eachTick(moving);
        });
        sink.add("perf-" + name + "-done", List.of(), 1, PerfTour::report);
    }

    private static List<String> beasts() {
        List<String> all = new java.util.ArrayList<>();
        Object[][] who = {{"cluster_dragon", 0, 6, 40, ""}, {"cluster_dragon", -26, 8, 44, ",Cell:123456789L,Wild:1"}, {"sky_dragon", 24, 8, 40, ""}, {"sky_dragon", 14, 16, 48, ""},
                {"young_dragon", -10, 2, 20, ""}, {"wyrm", 8, 2, 18, ""}, {"wyrm", -14, 12, 30, ""}, {"wyrm", 16, 0, 26, ""}, {"elder_wyrm", -4, 14, 34, ""}};
        for (Object[] w : who)
            all.add("execute as @p at @s rotated ~ 0 run summon endoverhaul:" + w[0] + " ^" + w[1] + " ^" + w[2] + " ^" + w[3] + " {NoAI:1b,NoGravity:1b,PersistenceRequired:1b,Tags:[\"perfbeast\"]" + w[4] + "}");
        return all;
    }

    private static final List<String> CROWD = List.of("aberrant_enderman", "breath_grazer", "chainbound_crawler", "chime_crawler", "chorus_crawler", "chorus_moth",
            "eggshell_knucklebone", "gale_scutter", "gloamfish", "hushed_peeled", "hushed_scutter", "knucklebone", "lith", "moonfish", "onlooker", "peeled", "puffwisp", "rasp", "scutter", "seam_crawler", "shardmole", "shellless_shulker",
            "shellward", "skylance", "skyray", "stilled", "storm_shardmole", "tear_cube", "tear_frog", "the_first", "vaulter", "void_drifter", "young_dragon",
            "custodian", "wick", "yoked", "minecraft:enderman", "minecraft:shulker", "minecraft:endermite");

    /** Four of each on the ground within 32 blocks of (x, z), always at the same spots. */
    private static void crowd(int x, int z) {
        ServerLevel end = server.getLevel(Level.END);
        // the tour's world is kept from run to run: without this each run adds its crowd to the last one's
        List<net.minecraft.world.entity.Entity> old = new java.util.ArrayList<>();
        for (var e : end.getAllEntities()) if (!(e instanceof net.minecraft.world.entity.player.Player)) old.add(e);
        old.forEach(net.minecraft.world.entity.Entity::discard);
        var r = net.minecraft.util.RandomSource.create(4);
        for (String id : CROWD)
            for (int i = 0; i < 4; i++) {
                int bx = x + r.nextInt(65) - 32, bz = z + r.nextInt(65) - 32;
                int y = Math.max(40, SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz));
                var e = BuiltInRegistries.ENTITY_TYPE.get(id.contains(":") ? ResourceLocation.parse(id) : EndOverhaul.id(id)).spawn(end, new BlockPos(bx, y, bz), MobSpawnType.COMMAND);
                if (e instanceof Mob m) m.setPersistenceRequired();
            }
    }

    private static boolean skipped(String name) {
        return !only.contains("perf") && !only.contains("perf-" + name);
    }

    private static void start(String label) {
        what = label;
        frames0 = frames;
        nanos0 = System.nanoTime();
    }

    private static void report() {
        if (what == null) return;
        long[] t = server.getTickTimesNanos();
        double sum = 0, max = 0;
        for (long v : t) {
            sum += v / 1e6;
            max = Math.max(max, v / 1e6);
        }
        double secs = (System.nanoTime() - nanos0) / 1e9;
        long n = frames - frames0;
        ServerLevel end = server.getLevel(Level.END);
        int mobs = 0;
        var kinds = new java.util.TreeMap<String, Integer>();
        for (var e : end.getAllEntities()) {
            mobs++;
            kinds.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), 1, Integer::sum);
        }
        EndOverhaul.LOGGER.info("TOUR PERF [{}]: server tick mean {} ms, worst {} ms (last {} ticks); client {} frames in {} s ({} ms a frame); {} entities, {} chunks, {} particles",
                what, String.format("%.2f", sum / t.length), String.format("%.1f", max), t.length, n, String.format("%.1f", secs),
                String.format("%.1f", secs * 1000 / Math.max(1, n)), mobs, end.getChunkSource().getLoadedChunksCount(), Minecraft.getInstance().particleEngine.countParticles());
        EndOverhaul.LOGGER.info("TOUR PERF kinds: {}", kinds);
        what = null;
    }
}
