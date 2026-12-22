package io.github.rowena151.endoverhaul.life;

import io.github.rowena151.endoverhaul.config.LifeCatchupConfig;
import io.github.rowena151.endoverhaul.registry.ModLife;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import io.github.rowena151.endoverhaul.coral.DomainCoralBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Life catch-up (Rowen, 2026-12-21: "newly generated chunks are easy, existing chunks are much harder. I don't care.
 * Find a way."). World gen decorates for the dragons alive; this brings loaded land to the life of the moment and keeps
 * it there.
 *
 * <ol>
 *   <li><b>State.</b> Each chunk stores the life its blocks show ({@link ChunkLife}, saved with the chunk): a
 *   signature of the looks at 9 points ({@link LifeLook}). A chunk never checked shows what world gen laid.</li>
 *   <li><b>Staleness.</b> A chunk is checked when it loads, and loaded chunks are swept round-robin for a changed
 *   <em>life key</em> ({@link LifeEnv#key}: each nearby domain's state, kill time and fading strength, the life-spot
 *   {@link LifeEpoch}, a slow clock). A check samples the live looks; a chunk whose blocks show another life starts a
 *   catch-up toward it.</li>
 *   <li><b>Catch-up.</b> The change crosses loaded land as a ragged front ({@link LifeFront}): in toward the Eyrie as life
 *   goes, out from it as life returns. A chunk's 256 columns are visited in the order the front reaches them, paced over
 *   {@code dieMinutes} or {@code reviveMinutes}; a chunk loaded after the change, or with no source near, takes a fixed
 *   shuffle at once ({@link CatchupPace#order}), and a new chunk {@code newChunkMinutes} (by default no time). Each column is read from its surface down, only in the sections
 *   whose palette holds a block that follows life, and each such block is brought to the column's live look by
 *   {@link LifeRules}.</li>
 *   <li><b>Budget.</b> Everything (checks, sweep, columns) stops for the tick at {@code budgetMicros},
 *   {@code blocksPerTick} changed or {@code readsPerTick} read; jobs share the tick round-robin.</li>
 * </ol>
 * Server thread only (chunk events are queued and drained on the tick); unloaded chunks are never loaded or touched
 * (a chunk unloaded mid-way keeps its progress in its attachment).
 */
public final class LifeCatchup {
    private LifeCatchup() {}

    /** One chunk's catch-up under way. */
    static final class Job {
        final long pos;
        final long target;
        final long start;
        final long duration;
        final boolean dying;
        final int[] order;
        final long mask;
        int progress;
        long redoAt = Long.MAX_VALUE;
        /** Duskcap cap blocks this job already settled (a cap is switched whole, once). */
        final Set<BlockPos> capsDone = new HashSet<>();

        /** The game time its next column falls due (a paced job not yet due costs the tick a map look-up and no more). */
        long nextAt() {
            return start + (duration * progress) / CatchupPace.COLUMNS;
        }

        Job(long pos, long target, long start, long duration, boolean dying, long mask, int[] order) {
            this.pos = pos;
            this.target = target;
            this.start = start;
            this.duration = duration;
            this.dying = dying;
            this.order = order;
            this.mask = mask;
        }
    }

    /** A test patch: an env over some chunks of a level that is not the End. */
    record Patch(LifeEnv env, Set<Long> chunks) {}

    /** One level's catch-up state. */
    static final class LevelState {
        final Set<Long> loaded = new LinkedHashSet<>();
        final ArrayDeque<Long> checks = new ArrayDeque<>();
        final Set<Long> checking = new HashSet<>();
        final Set<Long> fresh = new HashSet<>();
        /** Chunks loaded since their last check: a change they missed is past, so no front crosses them. */
        final Set<Long> arrived = new HashSet<>();
        final Map<Long, Job> jobs = new HashMap<>();
        final ArrayDeque<Long> jobOrder = new ArrayDeque<>();
        final Set<Long> ordered = new HashSet<>();
        final List<Patch> patches = new ArrayList<>();
        Iterator<Long> sweep;
        // stats
        long lastNanos, maxNanos, totalChanges, totalChecks, ticks, overTicks, maxCheckNanos, maxColumnNanos, maxDrainNanos, lastCpuNanos, maxCpuNanos;
        int lastChanges, lastReads, maxChanges;
    }

    private static final java.lang.management.ThreadMXBean THREADS = java.lang.management.ManagementFactory.getThreadMXBean();
    private static final boolean CPU_TIME = THREADS.isCurrentThreadCpuTimeSupported();

    /**
     * The server thread's own CPU time, ns (wall time where the JVM cannot tell): for the stats only, so a tick the OS or a
     * GC pause stalled is told apart from one whose own work ran over. The budget itself runs on wall time.
     */
    private static long cpu() {
        return CPU_TIME ? THREADS.getCurrentThreadCpuTime() : System.nanoTime();
    }

    /** Scales every pace (the smoke test, whose checks run inside one tick, sets 0: all due at once). */
    private static double paceScale = 1;

    public static void setPaceScale(double scale) {
        paceScale = Math.max(0, scale);
    }

    private static final Map<ResourceKey<Level>, LevelState> STATES = new ConcurrentHashMap<>();
    /** Chunk events, drained on the server thread: {pos, 1 load / 2 new load / 0 unload}. */
    private static final ConcurrentLinkedQueue<long[]> EVENTS = new ConcurrentLinkedQueue<>();
    /** Single End blocks to bring to the live look soon (a Duskcap set down by hand), drained in the tick's budget. */
    private static final ConcurrentLinkedQueue<Long> SOON = new ConcurrentLinkedQueue<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END && e.getChunk() instanceof LevelChunk c)
                EVENTS.add(new long[] {c.getPos().toLong(), e.isNewChunk() ? 2 : 1});
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) EVENTS.add(new long[] {e.getChunk().getPos().toLong(), 0});
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level) tick(level);
        });
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            ServerLevel end = e.getServer().getLevel(Level.END);
            if (end != null && LifeCatchupConfig.enabled()) warm(end);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            STATES.clear();
            EVENTS.clear();
            SOON.clear();
            paceScale = 1;
        });
    }

    /**
     * Runs every path a check and a column take once, at server start, before the first tick: the classes load, the saved
     * registries (domains, Hearts, life spots) are read from disk and the lattice's caches fill here rather than inside
     * the first catch-up tick (which, cold, took about 20 ms against a 0.5 ms budget). Reads only; changes nothing.
     */
    static void warm(ServerLevel end) {
        long t0 = System.nanoTime();
        try {
            LifeLook.Thresholds t = LifeEnv.thresholds();
            LifeRules.cares(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            CatchupPace.order(0);
            BlockPos spawn = end.getSharedSpawnPos();
            ChunkPos c = new ChunkPos(spawn);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    ChunkPos q = new ChunkPos(c.x + dx * 8, c.z + dz * 8);
                    LifeEnv.END.key(end, q);
                    int x = q.getMiddleBlockX(), z = q.getMiddleBlockZ();
                    LifeEnv.END.look(end, new BlockPos(x, 64, z), t);
                    LifeEnv.END.genLook(end, x, z, t);
                    LifeEnv.where(end, LifeEnv.END).inFen(new BlockPos(x, 64, z));
                    DomainCoralBlock.bleachAt(end, new BlockPos(x, 64, z));
                }
        } catch (RuntimeException ex) {
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.warn("Life catch-up warm-up failed (harmless: the first ticks run cold)", ex);
        }
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.debug("Life catch-up warmed in {} us", (System.nanoTime() - t0) / 1000);
    }

    /** Brings the block at {@code pos} (End) to the live look soon, within the catch-up budget (a Duskcap set down by hand). */
    public static void settleSoon(ServerLevel level, BlockPos pos) {
        if (level.dimension() == Level.END) SOON.add(pos.asLong());
    }

    private static LevelState state(ServerLevel level) {
        return STATES.computeIfAbsent(level.dimension(), k -> new LevelState());
    }

    /** The env for chunk {@code pos} in {@code level}: the End's, or the test patch holding it, or null. */
    private static LifeEnv env(ServerLevel level, LevelState st, long pos) {
        if (level.dimension() == Level.END) return LifeEnv.END;
        for (Patch p : st.patches) if (p.chunks().contains(pos)) return p.env();
        return null;
    }

    private static void enqueue(LevelState st, long pos) {
        if (st.checking.add(pos)) st.checks.add(pos);
    }

    /** One server tick of catch-up for {@code level}. */
    public static void tick(ServerLevel level) {
        if (!LifeCatchupConfig.enabled()) return;
        boolean end = level.dimension() == Level.END;
        long d0 = System.nanoTime();
        if (end) {
            long[] ev;
            while ((ev = EVENTS.poll()) != null) {
                LevelState st = state(level);
                if (ev[1] == 0) {
                    st.loaded.remove(ev[0]);
                    st.jobs.remove(ev[0]);
                    st.fresh.remove(ev[0]);
                    st.arrived.remove(ev[0]);
                } else {
                    st.loaded.add(ev[0]);
                    st.arrived.add(ev[0]);
                    if (ev[1] == 2) st.fresh.add(ev[0]);
                    enqueue(st, ev[0]);
                }
                st.sweep = null;
            }
        }
        LevelState st = STATES.get(level.dimension());
        if (st == null || st.loaded.isEmpty() && (!end || SOON.isEmpty())) return;
        long t0 = System.nanoTime(), cpu0 = cpu();
        st.maxDrainNanos = Math.max(st.maxDrainNanos, t0 - d0);
        CatchupPace.Budget b = new CatchupPace.Budget(LifeCatchupConfig.budgetMicros() * 1000L, LifeCatchupConfig.blocksPerTick(),
                LifeCatchupConfig.readsPerTick(), System::nanoTime);
        LifeLook.Thresholds t = LifeEnv.thresholds();
        long now = level.getGameTime();
        // 0. Single blocks set down by hand (Duskcaps): the live look at once.
        if (end) for (int n = SOON.size(); n > 0 && !b.spent(); n--) {
            BlockPos p = BlockPos.of(SOON.poll());
            LevelChunk chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            if (chunk == null) continue; // gone: its chunk is checked when it loads again
            if (!neighboursLoaded(level, chunk.getPos())) {
                SOON.add(p.asLong());
                continue;
            }
            BlockState s = chunk.getBlockState(p);
            if (!LifeRules.cares(s)) continue;
            LifeRules.Spot spot = new LifeRules.Spot();
            spot.look = LifeEnv.END.look(level, p, t);
            spot.lookAt = q -> LifeEnv.END.look(level, q, t);
            spot.end = true;
            spot.now = now;
            b.changed(LifeRules.settle(level, p, s, spot, LifeEnv.where(level, LifeEnv.END)));
            b.read(1);
        }
        // 1. Checks (chunks just loaded, or whose key changed).
        for (int n = 0, max = LifeCatchupConfig.checksPerTick(); n < max && !st.checks.isEmpty() && !b.spent(); n++) {
            long pos = st.checks.poll();
            st.checking.remove(pos);
            long c0 = System.nanoTime();
            check(level, st, pos, t, now);
            st.maxCheckNanos = Math.max(st.maxCheckNanos, System.nanoTime() - c0);
            st.totalChecks++;
        }
        // 2. Sweep: loaded chunks whose life key moved, or whose redo time came.
        for (int n = 0, max = Math.min(LifeCatchupConfig.sweepPerTick(), st.loaded.size()); n < max && !b.spent(); n++) {
            if (st.sweep == null || !st.sweep.hasNext()) st.sweep = st.loaded.iterator();
            long pos = st.sweep.next();
            if (st.checking.contains(pos)) continue;
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(pos), ChunkPos.getZ(pos));
            LifeEnv env = env(level, st, pos);
            if (chunk == null || env == null) continue;
            ChunkLife data = chunk.getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
            if (data == null || data.key() != env.key(level, chunk.getPos()) || data.redoAt() >= 0 && now >= data.redoAt()) enqueue(st, pos);
        }
        // 3. Jobs, round-robin.
        for (int n = st.jobOrder.size(); n > 0 && !b.spent(); n--) {
            Long pos = st.jobOrder.poll();
            Job job = st.jobs.get(pos);
            if (job != null && now < job.nextAt()) st.jobOrder.add(pos); // not due yet
            else if (job != null && work(level, st, job, b, t, now)) st.jobOrder.add(pos);
            else st.ordered.remove(pos);
        }
        long took = System.nanoTime() - t0;
        st.lastNanos = took;
        st.lastCpuNanos = cpu() - cpu0;
        st.maxCpuNanos = Math.max(st.maxCpuNanos, st.lastCpuNanos);
        st.ticks++;
        if (took > 2000L * LifeCatchupConfig.budgetMicros()) st.overTicks++;
        st.maxNanos = Math.max(st.maxNanos, took);
        st.lastChanges = b.changes();
        st.maxChanges = Math.max(st.maxChanges, b.changes());
        st.lastReads = b.reads();
        st.totalChanges += b.changes();
    }

    /** The live signature of a chunk: the live looks at its 9 sample points (each at its column's surface). */
    static long liveSignature(ServerLevel level, LevelChunk chunk, LifeEnv env, LifeLook.Thresholds t) {
        int[] looks = new int[LifeLook.SAMPLES];
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) {
                int lx = LifeLook.OFFSETS[i], lz = LifeLook.OFFSETS[j];
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
                looks[i * 3 + j] = env.look(level, new BlockPos(x0 + lx, y, z0 + lz), t);
            }
        return LifeLook.pack(looks);
    }

    /** The signature world gen laid down over a chunk. */
    static long genSignature(ServerLevel level, LevelChunk chunk, LifeEnv env, LifeLook.Thresholds t) {
        int[] looks = new int[LifeLook.SAMPLES];
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) looks[i * 3 + j] = env.genLook(level, x0 + LifeLook.OFFSETS[i], z0 + LifeLook.OFFSETS[j], t);
        return LifeLook.pack(looks);
    }

    /** Sections (bit per section index) whose palette may hold a block that follows life. */
    static long mask(LevelChunk chunk) {
        long m = 0;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length && i < 64; i++)
            if (!sections[i].hasOnlyAir() && sections[i].maybeHas(LifeRules::cares)) m |= 1L << i;
        return m;
    }

    /** Checks one chunk's life; starts, retargets or ends its catch-up. */
    private static void check(ServerLevel level, LevelState st, long pos, LifeLook.Thresholds t, long now) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(pos), ChunkPos.getZ(pos));
        LifeEnv env = env(level, st, pos);
        if (chunk == null || env == null) return;
        ChunkLife data = chunk.getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
        boolean fresh = data == null;
        st.fresh.remove(pos);
        boolean arrived = st.arrived.remove(pos);
        long shown = fresh ? genSignature(level, chunk, env, t) : data.shown();
        long live = liveSignature(level, chunk, env, t);
        long target = LifeLook.merge(shown, live);
        long key = env.key(level, chunk.getPos());
        boolean redo = !fresh && data.redoAt() >= 0 && now >= data.redoAt();
        // Part way through a catch-up toward another look, some columns already show that one: they must come back too.
        boolean partial = !fresh && data.catchingUp() && data.target() != target;
        Job job = st.jobs.get(pos);
        if (target == shown && !redo && !partial) {
            st.jobs.remove(pos);
            ChunkLife same = new ChunkLife(shown, key, shown, 0, fresh ? -1 : data.redoAt());
            if (!same.equals(data)) chunk.setData(ModLife.CHUNK_LIFE.get(), same); // unchanged: the chunk need not be saved again
            return;
        }
        if (job != null && job.target == target) {
            // Already on its way there: take the new key, so the sweep does not check it again every pass.
            if (!fresh && data.key() != key) chunk.setData(ModLife.CHUNK_LIFE.get(), new ChunkLife(data.shown(), key, data.target(), data.progress(), data.redoAt()));
            return;
        }
        long mask = mask(chunk);
        if (mask == 0 && !Crumbled.any(chunk)) {
            // Nothing here follows life: it shows the target at once.
            st.jobs.remove(pos);
            chunk.setData(ModLife.CHUNK_LIFE.get(), new ChunkLife(target, key, target, 0, -1));
            return;
        }
        // Part way, what the land was turning to counts too: life back before it was all grey is life coming back.
        boolean dying = LifeLook.dying(partial ? data.target() : shown, target);
        double minutes = env.minutes(fresh, dying);
        if (redo && target == shown && !partial) minutes = 0; // a clock ran out (coral): look the chunk over at once
        int progress = !fresh && data.target() == target && data.catchingUp() ? data.progress() : 0;
        long duration = CatchupPace.ticks(minutes * paceScale);
        // Resumed part way (the chunk was unloaded mid-way): the clock picks up where it stood. The columns done are gone
        // over again (each is left alone if it shows its look), as the order may not be the one they were done in.
        long start = now - (duration * progress) / CatchupPace.COLUMNS;
        int[] order = null;
        double speed = LifeCatchupConfig.frontSpeed() / 20;
        if (speed > 0 && duration > 0 && !fresh && !arrived && progress == 0) {
            LifeFront front = env.front(level, chunk.getPos().getMiddleBlockPosition(chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8)));
            if (front != null) {
                speed /= paceScale; // the test pace: the front keeps its width
                order = front.order(chunk.getPos().x, chunk.getPos().z, dying, speed, duration);
                start = now + front.delay(chunk.getPos().x, chunk.getPos().z, dying, speed, LifeCatchupConfig.frontSpan());
                // Its target moved on (a fading domain) after the front had come, or while it waited: it does not wait again.
                if (job != null && job.dying == dying) start = job.progress > 0 ? now : Math.min(start, job.start);
            }
        }
        job = new Job(pos, target, start, duration, dying, mask, order != null ? order : CatchupPace.order(pos));
        st.jobs.put(pos, job);
        if (st.ordered.add(pos)) st.jobOrder.add(pos);
        chunk.setData(ModLife.CHUNK_LIFE.get(), new ChunkLife(shown, key, target, progress, -1));
    }

    /** Works a job for this tick; false when it is finished or gone. */
    private static boolean work(ServerLevel level, LevelState st, Job job, CatchupPace.Budget b, LifeLook.Thresholds t, long now) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(job.pos), ChunkPos.getZ(job.pos));
        LifeEnv env = env(level, st, job.pos);
        if (chunk == null || env == null) {
            st.jobs.remove(job.pos);
            return false;
        }
        // A block changed at the chunk's edge updates its neighbours: with one not loaded, that would load (or generate) it on
        // the server thread. Wait until the chunk's neighbours are loaded too (a chunk at the loaded area's rim).
        if (!neighboursLoaded(level, chunk.getPos())) return true;
        LifeRules.Where where = LifeEnv.where(level, env);
        int due = CatchupPace.due(now - job.start, job.duration);
        int before = job.progress;
        while (job.progress < due && !b.spent()) {
            int col = job.order[job.progress];
            long c0 = System.nanoTime();
            boolean whole = column(level, chunk, env, where, job, col >> 4, col & 15, b, t, now);
            st.maxColumnNanos = Math.max(st.maxColumnNanos, System.nanoTime() - c0);
            if (!whole) break; // out of budget mid-column: again next tick
            job.progress++;
        }
        ChunkLife data = chunk.getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
        if (data == null) data = new ChunkLife(job.target, 0, job.target, 0, -1);
        if (job.progress >= CatchupPace.COLUMNS) {
            st.jobs.remove(job.pos);
            chunk.setData(ModLife.CHUNK_LIFE.get(), new ChunkLife(job.target, data.key(), job.target, 0,
                    job.redoAt == Long.MAX_VALUE ? -1 : job.redoAt));
            return false;
        }
        if (job.progress != before) chunk.setData(ModLife.CHUNK_LIFE.get(), new ChunkLife(data.shown(), data.key(), job.target, job.progress, -1));
        return true;
    }

    private static boolean neighboursLoaded(ServerLevel level, ChunkPos c) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if ((dx != 0 || dz != 0) && level.getChunkSource().getChunkNow(c.x + dx, c.z + dz) == null) return false;
        return true;
    }

    /** Brings one column to its live look; false if the budget ran out part way. */
    private static boolean column(ServerLevel level, LevelChunk chunk, LifeEnv env, LifeRules.Where where, Job job, int lx, int lz,
            CatchupPace.Budget b, LifeLook.Thresholds t, long now) {
        int x = chunk.getPos().getMinBlockX() + lx, z = chunk.getPos().getMinBlockZ() + lz;
        if (!env.covers(x, z)) return true;
        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
        if (top < level.getMinBuildHeight()) return true;
        LifeRules.Spot spot = new LifeRules.Spot();
        // The column takes the look of the sample it falls by in the chunk's target (9 points, about 5 blocks apart): no
        // life sum per column, and the chunk ends showing exactly the signature it records.
        spot.look = LifeLook.at(job.target, LifeLook.sampleOf(lx, lz));
        long slowest = 0;
        BlockState slowBlock = null;
        spot.end = env.end();
        spot.now = now;
        spot.lookAt = q -> env.look(level, q, t);
        spot.capsDone = job.capsDone;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = Math.min(sections.length - 1, chunk.getSectionIndex(top)); i >= 0; i--) {
            if (i >= 64 || (job.mask & 1L << i) == 0) continue;
            LevelChunkSection section = sections[i];
            int base = chunk.getMinBuildHeight() + (i << 4);
            for (int ly = Math.min(15, top - base); ly >= 0; ly--) {
                BlockState s = section.getBlockState(lx, ly, lz);
                b.read(1);
                if (!LifeRules.cares(s)) continue;
                if (!b.mayChange() || b.timeUp()) return false;
                p.set(x, base + ly, z);
                long s0 = System.nanoTime();
                int n = LifeRules.settle(level, p.immutable(), s, spot, where);
                long sn = System.nanoTime() - s0;
                if (sn > slowest) {
                    slowest = sn;
                    slowBlock = s;
                }
                if (n > 0) {
                    b.changed(n);
                    wisp(level, p, job.dying);
                }
            }
        }
        // Moss that crumbled away comes back with the rest, or the land would be thinner each time it died.
        if (LifeLook.moss(spot.look) == LifeLook.ALIVE)
            for (BlockPos q : Crumbled.column(chunk, lx, lz)) {
                if (!b.mayChange() || b.timeUp()) return false;
                int n = LifeRules.regrow(level, q, where);
                if (n > 0) {
                    b.changed(n);
                    wisp(level, q, false);
                }
            }
        job.redoAt = Math.min(job.redoAt, spot.redoAt);
        long slow = 20_000L * LifeCatchupConfig.budgetMicros(); // a column twenty budgets long is worth a line in the log
        if (slowest > slow)
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.debug("Life catch-up: slow block at {} {}: {} us ({})", x, z, slowest / 1000, slowBlock);
        return true;
    }

    /** Ash or motes off a block that changed under open air, to every player near enough to see them. */
    private static void wisp(ServerLevel level, BlockPos p, boolean dying) {
        if (!LifeCatchupConfig.particles() || level.random.nextDouble() >= LifeCatchupConfig.particleChance()) return;
        int count = LifeCatchupConfig.particleCount();
        if (count <= 0 || level.getBlockState(p.above()).isSolidRender(level, p.above())) return;
        SimpleParticleType type = dying ? ModWeather.LIFE_ASH.get() : ModWeather.LIFE_MOTE.get();
        double x = p.getX() + 0.5, y = p.getY() + 1.1, z = p.getZ() + 0.5, range = LifeCatchupConfig.particleRange();
        for (ServerPlayer player : level.players())
            if (player.distanceToSqr(x, y, z) <= range * range) level.sendParticles(player, type, true, x, y, z, count, 0.3, 0.05, 0.3, 0.0);
    }

    // ---- tests and the admin command ----

    /**
     * Has catch-up work the given chunks of a level that is not the End with {@code env} (a game test's patch). With
     * {@code fresh} their stored life is cleared, so they show what {@code env}'s gen look says, as a new chunk does.
     */
    public static void watch(ServerLevel level, LifeEnv env, Collection<ChunkPos> chunks, boolean fresh) {
        LevelState st = state(level);
        Set<Long> keys = new HashSet<>();
        for (ChunkPos c : chunks) {
            keys.add(c.toLong());
            LevelChunk chunk = level.getChunkSource().getChunkNow(c.x, c.z);
            if (fresh && chunk != null) chunk.removeData(ModLife.CHUNK_LIFE.get());
            st.loaded.add(c.toLong());
            st.jobs.remove(c.toLong());
            enqueue(st, c.toLong());
        }
        st.patches.add(new Patch(env, keys));
        st.sweep = null;
    }

    /** Stops working a test patch. */
    public static void unwatch(ServerLevel level, LifeEnv env) {
        LevelState st = STATES.get(level.dimension());
        if (st == null) return;
        for (Iterator<Patch> it = st.patches.iterator(); it.hasNext();) {
            Patch p = it.next();
            if (p.env() != env) continue;
            for (long k : p.chunks()) {
                st.loaded.remove(k);
                st.jobs.remove(k);
                st.checks.remove(k);
                st.checking.remove(k);
            }
            it.remove();
        }
        st.sweep = null;
    }

    /**
     * Whether a catch-up has the chunk at {@code pos} in hand, under way or waiting for its front: the blocks' own random
     * ticks then leave their look alone, or they would turn at random ahead of it. Server thread only.
     */
    public static boolean holds(ServerLevel level, BlockPos pos) {
        return catchingUp(level, new ChunkPos(pos));
    }

    /** Whether a catch-up is under way in this chunk. */
    public static boolean catchingUp(ServerLevel level, ChunkPos pos) {
        LevelState st = STATES.get(level.dimension());
        return st != null && st.jobs.containsKey(pos.toLong());
    }

    /** Whether this chunk waits for a life check. */
    public static boolean checkPending(ServerLevel level, ChunkPos pos) {
        LevelState st = STATES.get(level.dimension());
        return st != null && st.checking.contains(pos.toLong());
    }

    /**
     * Stats for a level: {jobs, queued checks, loaded, last tick ns, max tick ns, last changes, max changes, last reads, total changes,
     * total checks, ticks worked, ticks over twice the budget, worst check ns, worst column ns, worst event drain ns, last tick's
     * CPU ns, worst tick's CPU ns}.
     */
    public static long[] stats(ServerLevel level) {
        LevelState st = STATES.get(level.dimension());
        if (st == null) return new long[17];
        return new long[] {st.jobs.size(), st.checks.size(), st.loaded.size(), st.lastNanos, st.maxNanos, st.lastChanges, st.maxChanges, st.lastReads,
                st.totalChanges, st.totalChecks, st.ticks, st.overTicks, st.maxCheckNanos, st.maxColumnNanos, st.maxDrainNanos, st.lastCpuNanos, st.maxCpuNanos};
    }

    /** Clears the max-tick stats (tests measure from here). */
    public static void resetStats(ServerLevel level) {
        LevelState st = STATES.get(level.dimension());
        if (st == null) return;
        st.maxNanos = 0;
        st.maxChanges = 0;
        st.ticks = 0;
        st.overTicks = 0;
        st.maxCheckNanos = 0;
        st.maxColumnNanos = 0;
        st.maxDrainNanos = 0;
        st.maxCpuNanos = 0;
    }

    /** Queues a life check of every loaded chunk now (the admin command, tests). */
    public static void recheckAll(ServerLevel level) {
        LevelState st = STATES.get(level.dimension());
        if (st == null) return;
        for (long k : st.loaded) enqueue(st, k);
    }
}
