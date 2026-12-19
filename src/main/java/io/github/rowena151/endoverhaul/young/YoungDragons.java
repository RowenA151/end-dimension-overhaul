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
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> CALLS.clear());
        io.github.rowena151.endoverhaul.dragon.DragonBreathAge.register();
    }

    private static void tick(ServerLevel end) {
        long now = end.getGameTime();
        if (now % 20 == 0 && !CALLS.isEmpty()) tickCalls(end);
        if (now % Math.max(1, YoungDragonConfig.checkTicks()) != 0) return;
        if (YoungDragonConfig.enabled()) settleNear(end);
        tickYoung(end);
    }

    /** Every old wild nest within its settle reach of a player settles its young, if it has not this life. */
    public static void settleNear(ServerLevel end) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (ServerPlayer p : end.players()) {
            if (p.isSpectator()) continue;
            for (Domain w : l.domainsAround(p.getX() / e, p.getZ() / e)) {
                if (!w.isWild() || w.isYoung() || !seen.add(w.key())) continue;
                if (w.distance(p.getX() / e, p.getZ() / e) > w.radius() * YoungDragonConfig.settleReach()) continue;
                settle(end, w);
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

    /**
     * Settles wild nest {@code w}'s young, once a life: only while its dragon lives and is old enough. Returns the young
     * settled now (empty when it was not due, or no spot fit).
     */
    public static List<DomainRegistry.Young> settle(ServerLevel end, Domain w) {
        return settle(end, w, null);
    }

    /** As {@link #settle(ServerLevel, Domain)}, with {@code ground} (End blocks) in place of the island test when given (tests). */
    public static List<DomainRegistry.Young> settle(ServerLevel end, Domain w, @Nullable YoungSites.Ground ground) {
        if (!w.isWild() || w.isYoung()) return List.of();
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        DomainRegistry.Entry entry = reg.touch(w, end.getGameTime());
        if (entry.state() != DomainState.ACTIVE) return List.of();
        Long brood = reg.brood(w.key());
        if (brood != null && brood == entry.stateSince()) return List.of(); // settled (or found no room) this life
        if (ageStep(end, w) < YoungDragonConfig.minAgeStep()) return List.of();
        reg.setBrood(w.key(), entry.stateSince());
        return place(end, w, ground);
    }

    /**
     * Places nest {@code w}'s young now, whatever its age (tests, admin): as many as fit of the 1..max it wants.
     * {@code ground} (End blocks) stands in for the island test when given.
     */
    public static List<DomainRegistry.Young> place(ServerLevel end, Domain w, @Nullable YoungSites.Ground ground) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        List<YoungSites.Circle> others = new ArrayList<>();
        for (Domain o : l.domainsAround(w.centerX(), w.centerZ())) if (o.key() != w.key()) others.add(new YoungSites.Circle(o.centerX(), o.centerZ(), o.radius()));
        for (Domain y : DomainRegistry.youngDomains()) others.add(new YoungSites.Circle(y.centerX(), y.centerZ(), y.radius()));
        double radius = Math.max(1, Math.round(l.settings().wildRadius() * YoungDragonConfig.radiusShare()));
        var rules = new YoungSites.Rules(radius, YoungDragonConfig.rimMin(), YoungDragonConfig.rimMax(), YoungDragonConfig.clearance(), YoungDragonConfig.tries());
        long seed = end.getSeed() ^ w.key() * 0x9E3779B97F4A7C15L;
        int want = YoungSites.count(seed, YoungDragonConfig.max());
        List<double[]> sites = YoungSites.pick(new YoungSites.Circle(w.centerX(), w.centerZ(), w.radius()), others, want, rules, seed,
                (x, z) -> ground != null ? ground.at(x * e, z * e) : island(end, x * e, z * e));
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (var y : reg.youngOf(w.key())) used.add(y.index());
        List<DomainRegistry.Young> out = new ArrayList<>();
        for (double[] s : sites) {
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

    /**
     * Whether End (x, z) has an island under it: most of five columns round it (12 blocks apart) have ground. Loaded
     * chunks are read; others are worked out from the terrain noise, never loaded.
     */
    public static boolean island(ServerLevel end, double x, double z) {
        int solid = 0;
        int[][] at = {{0, 0}, {12, 0}, {-12, 0}, {0, 12}, {0, -12}};
        var gen = end.getChunkSource().getGenerator();
        for (int[] o : at) {
            int bx = (int) Math.floor(x) + o[0], bz = (int) Math.floor(z) + o[1];
            int y = end.hasChunk(bx >> 4, bz >> 4) ? end.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz)
                    : gen.getBaseHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, end, end.getChunkSource().randomState());
            if (y > end.getMinBuildHeight() + 10) solid++;
        }
        return solid >= 4;
    }

    /** End x, z of a young domain's island. */
    public static BlockPos home(ServerLevel end, DomainRegistry.Young y) {
        int e = EndLattice.get(end.getServer()).settings().endScale();
        int x = y.x() * e, z = y.z() * e;
        int top = end.hasChunk(x >> 4, z >> 4) ? end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : 64;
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
                scatter(end, y);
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
                int top = end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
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

    /** The parent died: its young scatter (the loaded ones fly off now, others when they load) and their domains fade. */
    public static int onParentDied(ServerLevel end, long parentKey) {
        int n = 0;
        for (DomainRegistry.Young y : DomainRegistry.get(end.getServer()).youngOf(parentKey)) if (scatter(end, y)) n++;
        return n;
    }

    private static boolean scatter(ServerLevel end, DomainRegistry.Young y) {
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        DomainRegistry.Entry entry = reg.peek(y.key());
        if (entry == null || entry.state() != DomainState.ACTIVE) return false;
        reg.setState(y.key(), DomainState.SLAIN, end.getGameTime());
        YoungDragon d = find(end, y);
        if (d != null) d.leave();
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
        BlockPos where = end.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, young.blockPosition());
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
