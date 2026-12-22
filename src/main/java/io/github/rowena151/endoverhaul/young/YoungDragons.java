package io.github.rowena151.endoverhaul.young;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.YoungDragonConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.DragonAge;
import io.github.rowena151.endoverhaul.dragon.DragonData;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.YoungSites;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Young dragons on the server (docs/20, "Young dragons"). An old living wild nest (its dragon at least
 * {@code youngDragons.minAgeStep} age steps old) settles one or two young dragons when a player comes near it: each on
 * an island at the rim of the parent's domain, on the side away from other dragons, its small domain (a third of a wild
 * one's) clear of every other dragon's; if no spot fits, none. A young domain is recorded in the domain registry and is
 * a real domain from then on (life, breath, weather, grounding), sent to clients like any other. The young dragon itself
 * appears on its island when a player comes near enough for its chunk to be loaded (no chunk is loaded for it), planting
 * a few Chain Posts the first time. Hurting one wakes its parent and sends it after the attacker; when the parent dies
 * the young scatter and their domains fade (over {@code life.fadeDays}) and are then forgotten.
 */
public final class YoungDragons {
    private YoungDragons() {}

    /** Loads the parent's chunk a few seconds, when a young dragon is hurt with its parent away, so it can answer. */
    private static final TicketType<ChunkPos> CALL = TicketType.create("endoverhaul_young_call", java.util.Comparator.comparingLong(ChunkPos::toLong), 100);

    /** A parent called while it was not loaded: who hurt its young, where, and until when to keep looking for it. */
    private record Call(UUID attacker, BlockPos where, long until) {}

    private static final Map<Long, Call> CALLS = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) tick(level);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            CALLS.clear();
            PENDING.clear();
        });
        io.github.rowena151.endoverhaul.dragon.DragonBreathAge.register();
    }

    private static void tick(ServerLevel end) {
        long now = end.getGameTime();
        if (now % 20 == 0 && !CALLS.isEmpty()) tickCalls(end);
        if (now % Math.max(1, YoungDragonConfig.checkTicks()) != 0) return;
        if (YoungDragonConfig.enabled()) settleNear(end);
        tickYoung(end);
    }

    /** Nests whose young are being placed off the tick thread now (their island search runs on a worker). */
    private static final java.util.Set<Long> PENDING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Every old wild nest within its settle reach of a player settles its young, if it has not this life. The island
     * search (terrain noise, no chunk loaded) runs on a background worker; the young are recorded back on the server
     * thread, checked once more against every domain then.
     */
    public static void settleNear(ServerLevel end) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator()) continue;
            for (Domain w : l.domainsAround(p.getX() / e, p.getZ() / e)) {
                if (!w.isWild() || w.isYoung() || !seen.add(w.key()) || PENDING.contains(w.key())) continue;
                if (w.distance(p.getX() / e, p.getZ() / e) > w.radius() * YoungDragonConfig.settleReach()) continue;
                settleAsync(end, w);
            }
        }
    }

    /** The age step of domain {@code d}'s dragon now (its domain's age), or -1 if it is dead. */
    public static int ageStep(ServerLevel end, Domain d) {
        DomainRegistry.Entry entry = DomainRegistry.get(end.getServer()).peek(d);
        long now = end.getGameTime();
        long age = entry == null ? now : DragonAge.ageTicks(entry.state() == DomainState.ACTIVE, entry.firstSeen(), entry.stateSince(), now);
        if (age < 0) return -1;
        return DragonAge.step(age, YoungDragonConfig.ageStepTicks(), YoungDragonConfig.ageSteps());
    }

    /** The parent's life (its stateSince) if nest {@code w} is due to settle its young now, else null. */
    @Nullable
    private static Long due(ServerLevel end, Domain w) {
        if (!w.isWild() || w.isYoung()) return null;
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        DomainRegistry.Entry entry = reg.touch(w, end.getGameTime());
        if (entry.state() != DomainState.ACTIVE) return null;
        Long brood = reg.brood(w.key());
        if (brood != null && brood == entry.stateSince()) return null; // settled (or found no room) this life
        if (ageStep(end, w) < YoungDragonConfig.minAgeStep()) return null;
        return entry.stateSince();
    }

    /**
     * Settles wild nest {@code w}'s young, once a life: only while its dragon lives and is old enough. Returns the young
     * settled now (empty when it was not due, or no spot fit). Searches on this thread (tests, the smoke test, admin);
     * the server's own settling ({@link #settleNear}) searches off it.
     */
    public static List<DomainRegistry.Young> settle(ServerLevel end, Domain w) {
        return settle(end, w, null);
    }

    /** As {@link #settle(ServerLevel, Domain)}, with {@code ground} (End blocks) in place of the island test when given (tests). */
    public static List<DomainRegistry.Young> settle(ServerLevel end, Domain w, @Nullable YoungSites.Ground ground) {
        Long since = due(end, w);
        if (since == null) return List.of();
        DomainRegistry.get(end.getServer()).setBrood(w.key(), since);
        return place(end, w, ground);
    }

    /** As {@link #settle(ServerLevel, Domain)}, its island search on a background worker, its young recorded later on the server thread. */
    private static void settleAsync(ServerLevel end, Domain w) {
        Long since = due(end, w);
        if (since == null || !PENDING.add(w.key())) return;
        Plan plan = plan(end, w);
        YoungSites.Ground noise = noiseIsland(end);
        net.minecraft.server.MinecraftServer server = end.getServer();
        java.util.concurrent.CompletableFuture
                .supplyAsync(() -> pick(plan, noise), net.minecraft.Util.backgroundExecutor())
                .whenCompleteAsync((sites, err) -> {
                    PENDING.remove(w.key());
                    ServerLevel now = server.getLevel(Level.END);
                    if (now == null) return;
                    if (err != null) {
                        EndOverhaul.LOGGER.warn("The young of {} could not look for islands", w, err);
                        return;
                    }
                    // the nest may have died or settled meanwhile: only the life the search was for settles
                    DomainRegistry reg = DomainRegistry.get(server);
                    if (!since.equals(due(now, w))) return;
                    reg.setBrood(w.key(), since);
                    commit(now, w, plan, sites);
                }, server);
    }

    /** What placing nest {@code w}'s young needs, gathered on the server thread: the parent, every other domain near, the rules. */
    private record Plan(YoungSites.Circle parent, List<YoungSites.Circle> others, int want, YoungSites.Rules rules, long seed, int endScale) {}

    private static Plan plan(ServerLevel end, Domain w) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        double radius = Math.max(1, Math.round(l.settings().wildRadius() * YoungDragonConfig.radiusShare()));
        var rules = new YoungSites.Rules(radius, YoungDragonConfig.rimMin(), YoungDragonConfig.rimMax(), YoungDragonConfig.clearance(),
                YoungDragonConfig.tries(), YoungDragonConfig.rimSamples());
        // every domain a young one at the rim could reach: the lattice's round the nest and round the rim's far points
        double reach = w.radius() * Math.max(rules.rimMin(), rules.rimMax()) + radius;
        Map<Long, Domain> near = new HashMap<>();
        double[][] at = {{0, 0}, {reach, 0}, {-reach, 0}, {0, reach}, {0, -reach}};
        for (double[] o : at)
            for (Domain d : Domains.around(l, w.centerX() + o[0], w.centerZ() + o[1])) if (d.key() != w.key()) near.putIfAbsent(d.key(), d);
        for (Domain y : DomainRegistry.youngDomains()) if (y.key() != w.key()) near.putIfAbsent(y.key(), y);
        List<YoungSites.Circle> others = new ArrayList<>();
        for (Domain d : near.values()) others.add(new YoungSites.Circle(d.centerX(), d.centerZ(), d.radius()));
        others.addAll(hearts(end, e));
        long seed = end.getSeed() ^ w.key() * 0x9E3779B97F4A7C15L;
        return new Plan(new YoungSites.Circle(w.centerX(), w.centerZ(), w.radius()), others, YoungSites.count(seed, YoungDragonConfig.max()), rules, seed, e);
    }

    /** The placed Dragon Hearts' mini-domains in the End, in lattice (Overworld) units. */
    private static List<YoungSites.Circle> hearts(ServerLevel end, int e) {
        List<YoungSites.Circle> out = new ArrayList<>();
        double r = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.heartRadius() / (double) e;
        for (BlockPos h : io.github.rowena151.endoverhaul.domain.HeartRegistry.get(end.getServer()).in(end.dimension().location().toString()))
            out.add(new YoungSites.Circle(h.getX() / (double) e, h.getZ() / (double) e, r));
        return out;
    }

    /** The sites for {@code plan}, {@code ground} taking End blocks. Pure but for {@code ground}: any thread. */
    private static List<double[]> pick(Plan plan, YoungSites.Ground ground) {
        int e = plan.endScale();
        return YoungSites.pick(plan.parent(), plan.others(), plan.want(), plan.rules(), plan.seed(), (x, z) -> ground.at(x * e, z * e));
    }

    /**
     * Places nest {@code w}'s young now, whatever its age (tests, admin): as many as fit of the 1..max it wants.
     * {@code ground} (End blocks) stands in for the island test when given.
     */
    public static List<DomainRegistry.Young> place(ServerLevel end, Domain w, @Nullable YoungSites.Ground ground) {
        Plan plan = plan(end, w);
        return commit(end, w, plan, pick(plan, ground != null ? ground : (x, z) -> island(end, x, z)));
    }

    /** Records the young at {@code sites}, each checked once more against every domain there now (server thread). */
    private static List<DomainRegistry.Young> commit(ServerLevel end, Domain w, Plan plan, List<double[]> sites) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = plan.endScale();
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        double radius = plan.rules().radius();
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (var y : reg.youngOf(w.key())) used.add(y.index());
        List<YoungSites.Circle> hearts = hearts(end, e);
        List<DomainRegistry.Young> out = new ArrayList<>();
        for (double[] s : sites) {
            // a domain that came since the search (another nest's young, a Heart) may stand there now
            List<YoungSites.Circle> there = new ArrayList<>(hearts);
            for (Domain d : Domains.around(l, s[0], s[1])) if (d.key() != w.key()) there.add(new YoungSites.Circle(d.centerX(), d.centerZ(), d.radius()));
            if (!YoungSites.clear(s[0], s[1], radius, there, 1.0)) continue;
            int index = 1;
            while (used.contains(index) && index < Domain.YOUNG_SLOTS - 1) index++;
            if (used.contains(index)) break;
            used.add(index);
            var y = new DomainRegistry.Young(w.cell().key(), w.wild(), index, (int) Math.floor(s[0]), (int) Math.floor(s[1]), (int) radius, null);
            reg.addYoung(y, end.getGameTime());
            out.add(y);
            EndOverhaul.LOGGER.info("A young dragon of {} settles at {} {} (End {} {}), its domain {} blocks", w, y.x(), y.z(), y.x() * e, y.z() * e, (int) radius * e);
        }
        if (out.isEmpty()) EndOverhaul.LOGGER.info("The young of {} found no island clear of the other dragons; none settle", w);
        return out;
    }

    /** Columns round a spot (End blocks apart) the island test reads: most must have ground. */
    private static final int[][] ISLAND = {{0, 0}, {12, 0}, {-12, 0}, {0, 12}, {0, -12}};

    /**
     * Whether End (x, z) has an island under it: most (4) of five columns round it (12 blocks apart) have ground. Loaded
     * chunks are read; others are worked out from the terrain noise, never loaded. Server thread.
     */
    public static boolean island(ServerLevel end, double x, double z) {
        var gen = end.getChunkSource().getGenerator();
        var rs = end.getChunkSource().randomState();
        return island(x, z, end.getMinBuildHeight(), (bx, bz) -> end.hasChunk(bx >> 4, bz >> 4) ? io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, bx, bz)
                : gen.getBaseHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, end, rs));
    }

    /** The island test from the terrain noise alone (no level read), safe on a worker thread as world gen is. */
    private static YoungSites.Ground noiseIsland(ServerLevel end) {
        var gen = end.getChunkSource().getGenerator();
        var rs = end.getChunkSource().randomState();
        int min = end.getMinBuildHeight();
        var heights = net.minecraft.world.level.LevelHeightAccessor.create(min, end.getHeight());
        return (x, z) -> island(x, z, min, (bx, bz) -> gen.getBaseHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, heights, rs));
    }

    private static boolean island(double x, double z, int minY, java.util.function.IntBinaryOperator height) {
        int solid = 0, missed = 0;
        for (int[] o : ISLAND) {
            int y = height.applyAsInt((int) Math.floor(x) + o[0], (int) Math.floor(z) + o[1]);
            if (y > minY + 10) solid++;
            else if (++missed > ISLAND.length - 4) return false; // two misses and four can no longer have ground
        }
        return solid >= 4;
    }

    /** End x, z of a young domain's island. */
    public static BlockPos home(ServerLevel end, DomainRegistry.Young y) {
        int e = EndLattice.get(end.getServer()).settings().endScale();
        int x = y.x() * e, z = y.z() * e;
        int top = end.hasChunk(x >> 4, z >> 4) ? io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : 64;
        return new BlockPos(x, top, z);
    }

    /** Each young: scatters when its parent is dead, fades away after, and shows itself to a player near its island. */
    public static void tickYoung(ServerLevel end) {
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        long now = end.getGameTime();
        for (DomainRegistry.Young y : reg.allYoung()) {
            long key = y.key();
            DomainRegistry.Entry entry = reg.peek(key);
            if (entry == null) continue;
            DomainRegistry.Entry parent = reg.peek(y.parentKey());
            boolean parentLives = parent == null || parent.state() == DomainState.ACTIVE;
            if (entry.state() == DomainState.ACTIVE && !parentLives) {
                scatter(end, y, null);
                continue;
            }
            if (entry.state() != DomainState.ACTIVE) {
                if (now - entry.stateSince() >= EndOverhaulConfig.lifeFadeTicks()) {
                    reg.removeYoung(key);
                    EndOverhaul.LOGGER.info("The young domain {} has faded away", y.domain());
                }
                continue;
            }
            BlockPos home = home(end, y);
            boolean near = false;
            double r = YoungDragonConfig.appearDistance();
            for (ServerPlayer p : end.players())
                if (!p.isSpectator() && Math.hypot(p.getX() - home.getX(), p.getZ() - home.getZ()) <= r) near = true;
            if (near) appear(end, y);
        }
    }

    /** The young dragon of {@code y}, loaded: the recorded one, one of its domain near its island (adopted), or null. */
    @Nullable
    public static YoungDragon find(ServerLevel end, DomainRegistry.Young y) {
        if (y.dragon() != null && end.getEntity(y.dragon()) instanceof YoungDragon d && !d.isRemoved()) return d;
        BlockPos home = home(end, y);
        double r = YoungDragonConfig.roamRadius() + 32;
        var near = end.getEntitiesOfClass(YoungDragon.class, new AABB(home).inflate(r, 256, r), d -> !d.isRemoved() && d.domainKey() == y.key());
        if (near.isEmpty()) return null;
        DomainRegistry.get(end.getServer()).setYoungDragon(y.key(), near.get(0).getUUID());
        return near.get(0);
    }

    /**
     * The young dragon of {@code y} on its island: found, or raised there when its island's chunks are loaded (never
     * loading any) and the one recorded is not about. Its first appearance plants its domain's Chain Posts. Null if it
     * cannot show now.
     */
    @Nullable
    public static YoungDragon appear(ServerLevel end, DomainRegistry.Young y) {
        YoungDragon d = find(end, y);
        if (d != null) return d;
        BlockPos home = home(end, y);
        int reach = (YoungDragonConfig.roamRadius() >> 4) + 1;
        // a recorded young may just be in a chunk not loaded yet: wait until all its range is, before raising another
        for (int cx = (home.getX() >> 4) - (y.dragon() == null ? 0 : reach); cx <= (home.getX() >> 4) + (y.dragon() == null ? 0 : reach); cx++)
            for (int cz = (home.getZ() >> 4) - (y.dragon() == null ? 0 : reach); cz <= (home.getZ() >> 4) + (y.dragon() == null ? 0 : reach); cz++)
                if (!end.hasChunk(cx, cz) || !end.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) return null;
        BlockPos ground = ground(end, home);
        if (ground == null) return null;
        d = ModYoungDragons.YOUNG_DRAGON.get().create(end);
        if (d == null) return null;
        d.settle(ground, y.key());
        d.moveTo(ground.getX() + 0.5, ground.getY() + YoungDragonConfig.glideHeightMin(), ground.getZ() + 0.5, end.random.nextFloat() * 360.0F, 0.0F);
        if (!end.addFreshEntity(d)) return null;
        boolean first = y.dragon() == null;
        DomainRegistry.get(end.getServer()).setYoungDragon(y.key(), d.getUUID());
        if (first) {
            int posts = 0;
            for (int i = 0; i < YoungDragonConfig.posts(); i++) {
                double a = i * Math.PI * 2 / Math.max(1, YoungDragonConfig.posts());
                int px = ground.getX() + (int) Math.round(Math.cos(a) * 20), pz = ground.getZ() + (int) Math.round(Math.sin(a) * 20);
                if (!end.hasChunk(px >> 4, pz >> 4)) continue;
                if (io.github.rowena151.endoverhaul.domain.PostReplant.plant(end, new ChunkPos(px >> 4, pz >> 4)) != null) posts++;
            }
            EndOverhaul.LOGGER.info("A young dragon of {} appears on its island at {} ({} Chain Posts)", y.domain(), ground, posts);
        }
        return d;
    }

    /** Ground (an island's top) on or near {@code home}, in loaded chunks; null over the void. */
    @Nullable
    public static BlockPos ground(ServerLevel end, BlockPos home) {
        for (int r = 0; r <= 32; r += 4)
            for (int i = 0; i < Math.max(1, r * 2); i++) {
                double a = i * Math.PI / Math.max(1, r);
                int x = home.getX() + (int) Math.round(Math.cos(a) * r), z = home.getZ() + (int) Math.round(Math.sin(a) * r);
                if (!end.hasChunk(x >> 4, z >> 4)) continue;
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (top > end.getMinBuildHeight() + 10) return new BlockPos(x, top, z);
            }
        return null;
    }

    /** Whether a young dragon still has a living domain (one from a spawn egg, with none, always does). */
    public static boolean belongs(ServerLevel end, YoungDragon d) {
        if (d.domainKey() == 0) return true;
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        DomainRegistry.Young y = reg.young(d.domainKey());
        if (y == null) return false;
        if (y.dragon() != null && !y.dragon().equals(d.getUUID())) return false; // a stale copy: the recorded one is the young
        DomainRegistry.Entry entry = reg.peek(d.domainKey());
        return entry != null && entry.state() == DomainState.ACTIVE;
    }

    /** The living parent of {@code d}, if it is loaded; else null. */
    @javax.annotation.Nullable
    static ClusterDragon parent(ServerLevel end, YoungDragon d) {
        DomainRegistry.Young y = d.domainKey() == 0 ? null : DomainRegistry.get(end.getServer()).young(d.domainKey());
        ClusterDragon p = y == null ? null : ClusterFights.find(end, y.parentKey());
        return p == null || !p.isAlive() ? null : p;
    }

    /** Where the parent of {@code d} fell, as near as anyone here knows (its nest, over the horizon), if it was slain; else null. For an Eyas first seen after. */
    @javax.annotation.Nullable
    static net.minecraft.world.phys.Vec3 slainParent(ServerLevel end, YoungDragon d) {
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        DomainRegistry.Young y = d.domainKey() == 0 ? null : reg.young(d.domainKey());
        if (y == null || y.dragon() != null && !y.dragon().equals(d.getUUID())) return null;
        DomainRegistry.Entry parent = reg.peek(y.parentKey());
        if (parent == null || parent.state() != DomainState.SLAIN) return null;
        ClusterLattice l = EndLattice.get(end.getServer());
        var nest = l.cluster(io.github.rowena151.endoverhaul.lattice.CellPos.fromKey(y.cell())).domain(y.parentWild());
        int e = l.settings().endScale();
        return nest == null ? null : new net.minecraft.world.phys.Vec3(nest.centerX() * e + 0.5, d.getY(), nest.centerZ() * e + 0.5);
    }

    /** The parent died: its young scatter (the loaded ones fly off now, others when they load) and their domains fade. */
    public static int onParentDied(ServerLevel end, long parentKey, @javax.annotation.Nullable net.minecraft.world.phys.Vec3 at) {
        int n = 0;
        for (DomainRegistry.Young y : DomainRegistry.get(end.getServer()).youngOf(parentKey)) if (scatter(end, y, at)) n++;
        return n;
    }

    /** {@code at}: where the parent fell, if it was just now. */
    private static boolean scatter(ServerLevel end, DomainRegistry.Young y, @javax.annotation.Nullable net.minecraft.world.phys.Vec3 at) {
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        DomainRegistry.Entry entry = reg.peek(y.key());
        if (entry == null || entry.state() != DomainState.ACTIVE) return false;
        reg.setState(y.key(), DomainState.SLAIN, end.getGameTime());
        YoungDragon d = find(end, y);
        if (d != null) d.leave(at);
        EndOverhaul.LOGGER.info("The young of {} scatter; their domain {} fades", y.domain().parentKey(), y.domain());
        return true;
    }

    /** A young dragon was killed: its small domain fades, as a slain dragon's does, and is then forgotten. */
    static void onKilled(ServerLevel end, YoungDragon d) {
        if (d.domainKey() == 0) return;
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        DomainRegistry.Young y = reg.young(d.domainKey());
        if (y == null || y.dragon() != null && !y.dragon().equals(d.getUUID())) return;
        reg.setState(y.key(), DomainState.SLAIN, end.getGameTime());
    }

    /**
     * A player hurt a young dragon: its parent wakes and comes after them. A parent far off comes in out of the sky
     * ({@code youngDragons.callDistance} from the attacker); one not loaded has its last chunk loaded a few seconds (as a
     * missing Eyrie dragon is fetched) and answers when it is.
     */
    public static void onHurt(ServerLevel end, YoungDragon young, Player attacker) {
        if (young.domainKey() == 0 || attacker.isSpectator()) return;
        DomainRegistry.Young y = DomainRegistry.get(end.getServer()).young(young.domainKey());
        if (y == null) return;
        BlockPos where = io.github.rowena151.endoverhaul.skylayer.SkyGround.heightmapPos(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, young.blockPosition());
        ClusterDragon parent = ClusterFights.find(end, y.parentKey());
        if (parent != null) {
            call(end, parent, attacker, where);
            return;
        }
        Domain pd = parentDomain(end, y);
        if (pd == null || !Domains.living(end, pd)) return; // no parent left to answer
        Long seen = DragonData.get(end.getServer()).lastSeen(y.parentKey());
        if (seen != null) {
            ChunkPos at = new ChunkPos(seen);
            end.getChunkSource().addRegionTicket(CALL, at, 2, at);
        }
        CALLS.put(y.parentKey(), new Call(attacker.getUUID(), where, end.getGameTime() + 100));
    }

    @Nullable
    private static Domain parentDomain(ServerLevel end, DomainRegistry.Young y) {
        return EndLattice.get(end.getServer()).cluster(y.domain().cell()).domain(y.parentWild());
    }

    private static void tickCalls(ServerLevel end) {
        for (var it = CALLS.entrySet().iterator(); it.hasNext();) {
            var c = it.next();
            Call call = c.getValue();
            Player p = end.getPlayerByUUID(call.attacker());
            if (p == null || end.getGameTime() > call.until()) {
                it.remove();
                continue;
            }
            ClusterDragon parent = ClusterFights.find(end, c.getKey());
            if (parent == null) continue;
            call(end, parent, p, call.where());
            it.remove();
        }
    }

    /** Sends {@code parent} after {@code attacker}: in out of the sky if it is far, then hunting them round {@code where}. */
    public static void call(ServerLevel end, ClusterDragon parent, Player attacker, BlockPos where) {
        double far = YoungDragonConfig.callDistance();
        if (parent.distanceTo(attacker) > far) {
            Vec3 dir = parent.position().subtract(attacker.position()).multiply(1, 0, 1);
            if (dir.lengthSqr() < 1.0e-4) dir = new Vec3(1, 0, 0);
            Vec3 at = attacker.position().add(dir.normalize().scale(far));
            double y = Math.min(end.getMaxBuildHeight() - 16, attacker.getY() + 40);
            if (end.isPositionEntityTicking(BlockPos.containing(at.x, y, at.z))) parent.moveTo(at.x, y, at.z, parent.getYRot(), 0);
        }
        parent.huntFor(attacker, where, YoungDragonConfig.angerTicks());
        EndOverhaul.LOGGER.info("{} hurt a young dragon; its parent {} comes after them", attacker.getName().getString(), parent.domainKey());
    }

    /** Whether {@code e} is a young dragon. */
    public static boolean isYoung(@Nullable Entity e) {
        return e instanceof YoungDragon;
    }
}
