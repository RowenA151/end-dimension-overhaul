package io.github.rowena151.endspeed;

import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * One run: in the Overworld and then in the End, make land in {@link #PLACES} places with nobody there, stand in some of them, fly over fresh land. A thread of
 * its own takes it step by step and hands the server what has to happen there, so the server ticks as in play.
 */
final class SpeedRun extends Thread {
    static final long SEED = Long.getLong("endspeed.seed", 20261214L);
    private static final Logger LOG = LogUtils.getLogger();
    /** Places land is made in, those of them stood in, and chunks from the middle of a place to its edge. */
    private static final int PLACES = Integer.getInteger("endspeed.places", 10), STANDS = Integer.getInteger("endspeed.stands", 5), REACH = 6;
    /** Ticks a place gets to settle, and is then measured for. */
    private static final int SETTLE = Integer.getInteger("endspeed.settle", 200), MEASURE = Integer.getInteger("endspeed.measure", 300);
    /** Blocks a tick: an elytra with rockets. */
    private static final double FLIGHT = 1.6;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("endspeed", Comparator.comparingLong(ChunkPos::toLong));
    private static final List<GarbageCollectorMXBean> GCS = ManagementFactory.getGarbageCollectorMXBeans();

    /** What only a client can tell. */
    interface Eyes {
        default void open() {}

        default void close(SpeedRun run, String where) {}

        /** Called every few ms while a stand or a flight is measured. */
        default void look(SpeedRun run) {}

        /** Whether there is a client, whose player takes the walk. */
        default boolean see() {
            return false;
        }

        default void quit() {}
    }

    private final MinecraftServer server;
    private final Eyes eyes;
    private final Map<String, Map<String, Double>> notes = new LinkedHashMap<>();
    private final List<Double> ticks = new ArrayList<>();
    private volatile boolean measuring;
    private volatile Runnable every;
    private volatile int ticked;
    private volatile long tickStart;
    private volatile boolean ticking;
    private ServerPlayer player;
    private EmbeddedChannel wire;

    SpeedRun(MinecraftServer server, Eyes eyes) {
        super("End speed");
        setDaemon(true);
        this.server = server;
        this.eyes = eyes;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> {
            tickStart = System.nanoTime();
            ticking = true;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> ticked());
    }

    static double uptime() {
        return ManagementFactory.getRuntimeMXBean().getUptime() / 1000.0;
    }

    void note(String where, String what, double much) {
        notes.computeIfAbsent(where, k -> new LinkedHashMap<>()).put(what, Math.round(much * 100) / 100.0);
        LOG.info("ENDSPEED {}: {} = {}", where, what, String.format("%.2f", much));
    }

    private void ticked() {
        ticking = false;
        if (measuring) ticks.add((System.nanoTime() - tickStart) / 1e6);
        if (wire != null) { // what its client's packets would do
            wire.releaseOutbound();
            player.doTick();
            player.connection.chunkSender.onChunkBatchReceivedByClient(64);
        }
        Runnable r = every;
        if (r != null) r.run();
        ticked++;
    }

    @Override
    public void run() {
        try {
            on(this::arrive);
            letGo(server.overworld()); // the land round the player is made first, or it would count as the first place's
            for (var where : List.of(Level.OVERWORLD, Level.END)) {
                String only = System.getProperty("endspeed.only", "");
                if (!where.location().getPath().contains(only)) continue;
                world(server.getLevel(where), where == Level.END ? "End" : "Overworld");
            }
            Files.writeString(FMLPaths.GAMEDIR.get().resolve("endspeed.json"), new GsonBuilder().setPrettyPrinting().create().toJson(notes));
            LOG.info("ENDSPEED done");
        } catch (Throwable t) {
            LOG.error("ENDSPEED failed", t);
        }
        if (eyes.see()) eyes.quit();
        else Runtime.getRuntime().halt(0); // the world is thrown away: no need to save it
    }

    private void world(ServerLevel level, String name) throws InterruptedException {
        List<ChunkPos> places = new ArrayList<>();
        for (int i = 0; i < PLACES; i++) { // a spiral from 3,000 blocks out to 12,000
            double a = i * 2.4, r = 3000 + 9000.0 * i / PLACES;
            places.add(new ChunkPos((int) (r * Math.cos(a)) >> 4, (int) (r * Math.sin(a)) >> 4));
        }
        String[] list = System.getProperty("endspeed.at", "").split(","); // to look closer at some spots, the first only to warm up
        if (list[0].contains(":")) {
            places.clear();
            for (String spot : list) places.add(new ChunkPos(Integer.parseInt(spot.split(":")[0]) >> 4, Integer.parseInt(spot.split(":")[1]) >> 4));
        }
        int side = 2 * REACH + 1, chunks = side * side;
        double wall = 0, cpu = 0, makers = 0, warm = 0;
        List<Double> each = new ArrayList<>();
        ticks.clear();
        measuring = true;
        for (int i = 0; i < places.size(); i++) {
            ChunkPos p = places.get(i);
            long t0 = System.nanoTime(), c0 = cpu(), m0 = makers();
            on(() -> level.getChunkSource().addRegionTicket(TICKET, p, REACH, p, true));
            until(level, p, REACH);
            double ms = (System.nanoTime() - t0) / 1e6 / chunks;
            each.add(ms);
            LOG.info("ENDSPEED {} place {} at chunk {}: {} ms a chunk, threads that make land {}", name, i, p, ms, (makers() - m0) / 1e6 / chunks);
            if (i > 0) { // the first place warms the code up
                wall += ms;
                cpu += (cpu() - c0) / 1e6 / chunks;
                makers += (makers() - m0) / 1e6 / chunks;
                if (i >= places.size() / 2) warm += (makers() - m0) / 1e6 / chunks;
            }
        }
        measuring = false;
        note(name + " land", "ms a chunk", wall / (places.size() - 1));
        note(name + " land", "processor ms a chunk", cpu / (places.size() - 1));
        note(name + " land", "of that the threads that make land", makers / (places.size() - 1)); // the rest: ticks, saving, memory, and Java compiling what is new to it
        note(name + " land", "the same in the second half of the places", warm / (places.size() - Math.max(1, places.size() / 2))); // Java has compiled most of it by then
        note(name + " land", "slowest place, ms a chunk", each.stream().skip(1).mapToDouble(d -> d).max().orElse(0));
        LOG.info("ENDSPEED {} places, ms a chunk: {}", name, each);
        ticks(name + " land");
        if (Boolean.getBoolean("endspeed.landonly")) return;
        for (ChunkPos p : places) on(() -> level.getChunkSource().removeRegionTicket(TICKET, p, REACH, p, true));

        List<double[]> stood = new ArrayList<>();
        double[] sum = null;
        for (int i = 0; i < STANDS; i++) {
            ChunkPos p = places.get(1 + i * (places.size() - 1) / STANDS);
            arriveAt(level, p, 200);
            until(level, p, 3);
            on(() -> onGround(level, p));
            letGo(level);
            await(SETTLE);
            ChunkPos at = get(() -> new ChunkPos(player.blockPosition()));
            LOG.info("ENDSPEED {} stand {} at {} in {}", name, i, get(() -> player.blockPosition()), get(() -> level.getBiome(player.blockPosition()).getRegisteredName()));
            measure(name + " stand " + i, () -> await(MEASURE));
            note(name + " stand " + i, "creatures and things", get(() -> {
                int n = 0;
                for (var e : level.getAllEntities()) n++;
                return n;
            }));
        }
        average(name);

        ChunkPos from = new ChunkPos(-9000 >> 4, 2000 >> 4);
        arriveAt(level, from, 160);
        until(level, from, 6);
        letGo(level);
        int[] seen = new int[2];
        measure(name + " flight", () -> {
            every = () -> {
                move(level, player.getX() + FLIGHT, 160, player.getZ());
                ChunkPos c = new ChunkPos(player.blockPosition());
                seen[0]++;
                if (level.getChunkSource().getChunkNow(c.x + 5, c.z) == null) seen[1]++;
            };
            await(2 * MEASURE);
            every = null;
        });
        note(name + " flight", "% of the time land 5 chunks ahead was missing", 100.0 * seen[1] / seen[0]);
        on(System::gc);
        sleep(500);
        Runtime r = Runtime.getRuntime();
        note(name + " flight", "MB in memory after it", (r.totalMemory() - r.freeMemory()) / 1048576.0);
    }

    private interface Step {
        void run() throws InterruptedException;
    }

    /** Ticks, frames, processor and collections while {@code step} lasts. */
    private void measure(String where, Step step) throws InterruptedException {
        on(ticks::clear);
        hung.again();
        measuring = true;
        eyes.open();
        long t0 = System.nanoTime(), c0 = cpu(), g0 = collected();
        step.run();
        eyes.close(this, where);
        measuring = false;
        double wall = System.nanoTime() - t0;
        ticks(where);
        note(where, "processors busy", (cpu() - c0) / wall);
        note(where, "% of the time collecting memory", 100 * (collected() - g0) * 1e6 / wall);
    }

    private void ticks(String where) {
        double[] t = get(() -> ticks.stream().mapToDouble(d -> d).toArray());
        if (t.length == 0) return;
        Arrays.sort(t);
        note(where, "ms a tick", Arrays.stream(t).average().orElse(0));
        note(where, "ms a tick, middle", t[t.length / 2]);
        note(where, "ms a tick, slowest 5%", t[(int) (t.length * 0.95)]);
        note(where, "longest tick ms", t[t.length - 1]);
    }

    private void average(String name) {
        Map<String, Double> sum = new LinkedHashMap<>();
        for (int i = 0; i < STANDS; i++) notes.get(name + " stand " + i).forEach((k, v) -> sum.merge(k, v / STANDS, Double::sum));
        sum.forEach((k, v) -> note(name + " stand, all", k, v));
    }

    private static long cpu() {
        return ((com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean()).getProcessCpuTime();
    }

    /** Processor time so far of each of the game's workers (and C2ME's), which make the land; one that has ended keeps its last. */
    private static final Map<Long, Long> MAKERS = new java.util.HashMap<>();

    private static long makers() {
        var threads = ManagementFactory.getThreadMXBean();
        for (var info : threads.getThreadInfo(threads.getAllThreadIds()))
            if (info != null && info.getThreadName().toLowerCase(java.util.Locale.ROOT).matches("(worker-main|c2me).*"))
                MAKERS.merge(info.getThreadId(), threads.getThreadCpuTime(info.getThreadId()), Math::max);
        return MAKERS.values().stream().mapToLong(t -> t).sum();
    }

    private static long collected() {
        return GCS.stream().mapToLong(GarbageCollectorMXBean::getCollectionTime).sum();
    }

    private static boolean stands(ServerLevel level, ChunkPos p, int reach) {
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) if (level.getChunkSource().getChunkNow(p.x + x, p.z + z) == null) return false;
        return true;
    }

    private void until(ServerLevel level, ChunkPos p, int reach) throws InterruptedException {
        int looks = 0;
        long t0 = System.nanoTime();
        while (!get(() -> stands(level, p, reach))) {
            sleep(5);
            if (++looks % 20 == 0) makers(); // workers come and go
            if (System.nanoTime() - t0 > 300e9) throw new IllegalStateException("no land at " + p + " after five minutes");
        }
    }

    /** Until the land left behind is gone: the game takes all the time a tick has to spare for that, and every tick would look like a full one. */
    private void letGo(ServerLevel level) throws InterruptedException {
        for (int last = -1, still = 0; still < 5; await(10)) {
            int n = get(() -> level.getChunkSource().getLoadedChunksCount());
            still = n == last ? still + 1 : 0;
            last = n;
        }
    }

    /** The first player there is, or one with nobody behind it. */
    private void arrive() {
        if (!server.getPlayerList().getPlayers().isEmpty()) {
            player = server.getPlayerList().getPlayers().get(0);
            return;
        }
        var sees = new ClientInformation("en_us", 12, ChatVisiblity.FULL, true, 0, Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new CommonListenerCookie(new GameProfile(UUID.randomUUID(), "end_speed"), 0, sees, false);
        ServerPlayer p = new ServerPlayer(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
        var conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel w = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, p, cookie);
        p.setGameMode(GameType.CREATIVE);
        player = p;
        wire = w;
    }

    /** On the highest ground near the middle of a place, two blocks up; where there is none, in the air. */
    private void onGround(ServerLevel level, ChunkPos p) {
        int bx = p.getMinBlockX(), bz = p.getMinBlockZ(), by = level.getMinBuildHeight();
        for (int x = -40; x <= 40; x += 4)
            for (int z = -40; z <= 40; z += 4) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getMinBlockX() + x, p.getMinBlockZ() + z);
                if (y > by) {
                    by = y;
                    bx = p.getMinBlockX() + x;
                    bz = p.getMinBlockZ() + z;
                }
            }
        go(level, bx, by > level.getMinBuildHeight() ? by + 2 : 90, bz);
    }

    /** Sends the player there, and again if another mod moved who came into this dimension to a place of its own (End's Phantasm does). */
    private void arriveAt(ServerLevel level, ChunkPos p, double y) throws InterruptedException {
        for (int tries = 0; tries < 5; tries++) {
            on(() -> go(level, p.getMinBlockX(), y, p.getMinBlockZ()));
            await(20);
            if (get(() -> player.level() == level && new ChunkPos(player.blockPosition()).getChessboardDistance(p) <= 2)) return;
            LOG.info("ENDSPEED the player was moved away from {}: sent there again", p);
        }
    }

    private void go(ServerLevel level, double x, double y, double z) {
        player.getAbilities().mayfly = player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, x + 0.5, y, z + 0.5, player.getYRot(), 10);
        if (wire == null) return;
        player.hasChangedDimension();
        level.getChunkSource().move(player); // a client's next step would tell
    }

    private void move(ServerLevel level, double x, double y, double z) {
        if (wire == null) {
            player.teleportTo(level, x, y, z, player.getYRot(), 10);
            return;
        }
        player.moveTo(x, y, z);
        level.getChunkSource().move(player);
    }

    /** Writes down what a thread is at when a tick or a frame of its hangs, every 10 ms while it does. */
    static final class Hung {
        private static final int DEEP = 28, MOST = 60;
        private long next;
        private int told;

        /** Each place measured has its own {@link #MOST}. */
        void again() {
            told = 0;
        }

        void look(Thread t, String what, long since, int ms) {
            long now = System.nanoTime(), took = (now - since) / 1_000_000;
            if (took < ms || now < next || told >= MOST) return;
            next = now + 10_000_000;
            told++;
            StringBuilder at = new StringBuilder();
            StackTraceElement[] stack = t.getStackTrace();
            for (int i = 0; i < Math.min(DEEP, stack.length); i++) at.append("\n    ").append(stack[i]);
            LOG.info("ENDSPEED a {} has taken {} ms already, at{}", what, took, at);
        }
    }

    private final Hung hung = new Hung();

    private void await(int n) throws InterruptedException {
        int until = ticked + n;
        while (ticked < until) {
            sleep(2);
            if (!measuring) continue;
            if (ticking) hung.look(server.getRunningThread(), "tick", tickStart, 30); // in this order, or a tick just begun is taken for the one before it
            eyes.look(this);
        }
    }

    private void on(Runnable r) {
        server.submit(r).join();
    }

    private <T> T get(Supplier<T> s) {
        return server.submit(s).join();
    }
}
