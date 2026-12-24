package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.under.DeepSpawner;
import io.github.rowena151.endoverhaul.under.HushedShoals;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Who does a player meet in the deep layer and the cave biomes, and what are they doing? {@code ./gradlew runSmokeTest -PsmokeOnly=deepwatch}
 * (about ten minutes): a survival player that nothing can kill stands {@link #STAY} ticks in each of {@link #VISITS} places of every deep and
 * cave biome, on a server that runs as fast as it can. The log tells for every creature how soon one was in plain sight, how
 * many there were, which goals they spent their time on, how they left (and how many of them before the player's eyes), and whether any stood stuck. Fails if a biome
 * showed the player nothing at all. {@code -PsmokeJvmArgs=-Dendoverhaul.deepwatch=bone,hanging} looks at only those biomes.
 */
final class DeepWatch {
    private static final int VISITS = Integer.getInteger("endoverhaul.deepwatchVisits", 3), STAY = Integer.getInteger("endoverhaul.deepwatchTicks", 6000), LOOK = 20, LOAD = 200, STILL = 2400, APART = 400;
    /** How far off a creature still counts as met, if nothing hides it, and how far off it is counted at all. */
    private static final double SIGHT = 32, ABOUT = 56;

    /** {@code cave}: the chamber it is in, where the watcher takes the floor with the best view (its middle may be a trunk or a heart). */
    private record Spot(String biome, Vec3 at, boolean ground, @javax.annotation.Nullable CaveSites.Site cave) {}

    /** What is known of one creature. */
    private static final class Seen {
        String type;
        Vec3 last, before;
        int since;
        boolean watched, stuck, inSight;
        double far;
    }

    private static final class Tally {
        int first = -1, sum, most, came, stuck, looks, vanished;
        double way;
        final Map<String, Integer> goals = new TreeMap<>(), left = new TreeMap<>();
    }

    private final MinecraftServer server;
    private final ServerLevel end;
    private final EmbeddedChannel wire;
    private final ServerPlayer watcher;
    private final Runnable passed;
    private final List<Spot> spots = new ArrayList<>();
    private final Map<Mob, Seen> seen = new HashMap<>();
    private final Map<Mob, String> deaths = new WeakHashMap<>();
    private final Map<String, Tally> tallies = new TreeMap<>();
    private final Map<String, Integer> hurt = new TreeMap<>(), met = new TreeMap<>(), visits = new TreeMap<>();
    /** Swimmers that are out of the water just now. */
    private final Set<Mob> dry = new HashSet<>();
    private int spot = -1, at;
    private Vec3 view = Vec3.ZERO;
    private boolean over;

    private DeepWatch(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        find(EndLattice.forSeed(end.getSeed()));
        var sees = new net.minecraft.server.level.ClientInformation("en_us", 12, net.minecraft.world.entity.player.ChatVisiblity.FULL, true, 0,
                net.minecraft.world.entity.player.Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new net.minecraft.server.network.CommonListenerCookie(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "deep_watcher"), 0, sees, false);
        watcher = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        wire = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, watcher, cookie);
        watcher.setGameMode(GameType.SURVIVAL);
        watcher.getAbilities().invulnerable = Boolean.getBoolean("endoverhaul.deepwatchLeftAlone"); // nothing hunts it: how they live by themselves
        watcher.setNoGravity(true);
        next();
    }

    static void start(MinecraftServer server, Runnable passed) {
        DeepWatch w = new DeepWatch(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> w.tick());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (!(e.getEntity() instanceof Mob m) || !w.seen.containsKey(m)) return;
            w.deaths.put(m, by(e.getSource()));
            BlockPos p = m.blockPosition();
            EndOverhaul.LOGGER.info("DEEPWATCH death: {} of {} at {}, {} blocks off, in {} on {}, water {}", m.getType().toShortString(), by(e.getSource()), p.toShortString(), (int) m.distanceTo(w.watcher),
                    w.end.getBlockState(p).getBlock(), w.end.getBlockState(p.below()).getBlock(),
                    BlockPos.findClosestMatch(p, 12, 12, q -> w.end.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER)).map(q -> q.subtract(p).toShortString()).orElse("nowhere near"));
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) -> {
            if (e.getEntity() != w.watcher || w.at <= 0) return;
            if (e.getSource().getEntity() != null) w.hurt.merge(by(e.getSource()), 1, Integer::sum);
            e.setAmount(Math.min(e.getAmount(), 1)); // it feels the blow, and lives
        });
        server.tickRateManager().requestGameToSprint(w.spots.size() * (STAY + LOAD) + 2000);
    }

    private static String by(net.minecraft.world.damagesource.DamageSource s) {
        return s.getMsgId() + (s.getEntity() == null ? "" : " by " + s.getEntity().getType().toShortString());
    }

    // ---------------------------------------------------------------- where to stand
    private void find(ClusterLattice l) {
        String only = System.getProperty("endoverhaul.deepwatch", "");
        var c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), ox = c0.centerX() * e, oz = c0.centerZ() * e;
        CaveSites sites = CaveBiomeDensity.sites(l);
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Kind kind = sites.kinds().get(k);
            String name = kind.id().substring(kind.id().indexOf(':') + 1);
            if (!wanted(only, name)) continue;
            List<CaveSites.Site> here = new ArrayList<>();
            int cx = Math.floorDiv(ox, kind.cell()), cz = Math.floorDiv(oz, kind.cell());
            for (int r = 0; r < 40 && here.size() < VISITS; r++)
                for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
                    CaveSites.Site s = Math.max(Math.abs(i), Math.abs(j)) == r && here.size() < VISITS ? sites.site(k, cx + i, cz + j) : null;
                    if (s != null) here.add(s);
                }
            for (var s : here) spots.add(new Spot(name, new Vec3(s.x() + 0.5, (s.floor() + s.top()) / 2.0, s.z() + 0.5), true, s));
        }
        DeepLayer layer = DeepLayerDensity.layer(l);
        int cell = layer.settings().cell(), sx = Math.floorDiv(ox, cell), sz = Math.floorDiv(oz, cell);
        for (boolean hushed : new boolean[] {false, true}) {
            String name = hushed ? "hushed_shoals" : "deep_shelf";
            if (!wanted(only, name)) continue;
            List<Vec3> here = new ArrayList<>();
            for (int r = 0; r < 80 && here.size() < VISITS; r++)
                for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
                    DeepLayer.Slab s = Math.max(Math.abs(i), Math.abs(j)) == r && here.size() < VISITS ? layer.slab(sx + i, sz + j) : null;
                    if (s == null || s.r() < 14 || s.hasSpout() || HushedShoals.in(l, (int) s.x(), (int) s.z()) != hushed
                            || HangingWatersSource.wet(l, (int) s.x(), (int) s.z()) || DragonfallSource.in(l, (int) s.x(), (int) s.z())) continue;
                    Vec3 p = new Vec3(s.x(), s.top() + 6, s.z());
                    if (apart(here, p)) here.add(p);
                }
            for (Vec3 p : here) spots.add(new Spot(name, p, true, null));
        }
        if (wanted(only, "hanging_waters")) {
            List<Vec3> here = new ArrayList<>();
            for (int r = 0; r < 200 && here.size() < VISITS; r++)
                for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r || here.size() >= VISITS) continue;
                    var c = HangingWatersSource.column(l, ox + i * 24, oz + j * 24);
                    Vec3 p = new Vec3(ox + i * 24 + 0.5, (c.top + c.bottom) / 2.0, oz + j * 24 + 0.5);
                    if (c.depth >= 10 && apart(here, p)) here.add(p);
                }
            for (Vec3 p : here) spots.add(new Spot("hanging_waters", p, false, null));
        }
        if (wanted(only, "bone_shoals")) {
            var falls = DragonfallSource.falls(l);
            int big = falls.settings().cell(), n = 0;
            for (int r = 0; r < 12 && n < VISITS; r++)
                for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
                    var s = Math.max(Math.abs(i), Math.abs(j)) == r && n < VISITS ? falls.site(Math.floorDiv(ox, big) + i, Math.floorDiv(oz, big) + j) : null;
                    if (s == null) continue;
                    n++;
                    spots.add(new Spot("bone_shoals", new Vec3(s.x() + 12.5, -10, s.z() + 12.5), true, null));
                }
        }
    }

    private static boolean wanted(String only, String name) {
        if (only.isEmpty()) return true;
        for (String o : only.split(",")) if (name.contains(o)) return true;
        return false;
    }

    private static boolean apart(List<Vec3> here, Vec3 p) {
        return here.stream().allMatch(q -> q.distanceTo(p) > APART);
    }

    private void next() {
        spot++;
        at = -LOAD;
        seen.clear();
        tallies.clear();
        hurt.clear();
        if (spot < spots.size()) stand();
    }

    /** The spot of a chamber's floor from which one sees farthest all round. */
    private Vec3 lookout(CaveSites.Site s) {
        Vec3 best = new Vec3(s.x() + 0.5, (s.floor() + s.top()) / 2.0, s.z() + 0.5);
        double most = 0;
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 6, d = i < 12 ? 7 : 12;
            BlockPos feet = BlockPos.containing(s.x() + Math.cos(a) * d, s.floor() + 4, s.z() + Math.sin(a) * d);
            for (int k = 0; k < 8 && end.getBlockState(feet.below()).isAir(); k++) feet = feet.below();
            if (!end.getBlockState(feet).isAir() || !end.getBlockState(feet.above()).isAir() || end.getBlockState(feet.below()).isAir()) continue;
            Vec3 eye = Vec3.atBottomCenterOf(feet).add(0, 1.6, 0);
            double sum = 0;
            for (int k = 0; k < 16; k++) {
                Vec3 to = eye.add(new Vec3(24, 0, 0).yRot(k * (float) Math.PI / 8));
                sum += end.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, watcher)).getLocation().distanceTo(eye);
            }
            if (sum <= most) continue;
            most = sum;
            best = Vec3.atBottomCenterOf(feet);
        }
        return best;
    }

    /** Puts the watcher where it belongs: on the ground under the spot, or in the middle of the water. */
    private void stand() {
        Spot s = spots.get(spot);
        end.getChunk(BlockPos.containing(s.at()));
        if (at == -LOAD || at == -10) view = s.cave() == null ? s.at() : lookout(s.cave()); // looked for again once it is all there
        Vec3 p = view;
        if (s.ground()) {
            BlockPos.MutableBlockPos m = BlockPos.containing(p).mutable();
            for (int i = 0; i < 40; i++, m.move(0, -1, 0))
                if (end.getBlockState(m).getCollisionShape(end, m).isEmpty() && end.getBlockState(m.above()).getCollisionShape(end, m.above()).isEmpty() && !end.getBlockState(m.below()).isAir()) {
                    p = Vec3.atBottomCenterOf(m);
                    break;
                }
        }
        if (at == -LOAD) {
            watcher.teleportTo(end, p.x, p.y, p.z, 0, 0);
            watcher.hasChangedDimension();
        } else watcher.absMoveTo(p.x, p.y, p.z, at % 360, 0);
        watcher.setDeltaMovement(Vec3.ZERO);
        end.getChunkSource().move(watcher);
    }

    // ---------------------------------------------------------------- watching
    private void tick() {
        if (over) return;
        wire.releaseOutbound(); // no client reads them
        watcher.doTick();
        watcher.connection.chunkSender.onChunkBatchReceivedByClient(64);
        if (spot >= spots.size()) {
            finish();
            return;
        }
        watcher.setHealth(watcher.getMaxHealth());
        watcher.setAirSupply(watcher.getMaxAirSupply());
        watcher.getFoodData().setFoodLevel(20);
        at++;
        for (Mob m : seen.keySet())
            if (m instanceof io.github.rowena151.endoverhaul.waterkin.WaterKin k && k.isAlive() && dry.contains(k) == k.isInWater()) {
                if (dry.add(k)) EndOverhaul.LOGGER.info("DEEPWATCH out of the water: {} at {}, going {}, over {}, under {}", k.getType().toShortString(), k.position(), k.getDeltaMovement(),
                        end.getBlockState(k.blockPosition().below()).getBlock(), end.getBlockState(BlockPos.containing(k.position().add(0, k.getBbHeight() + 0.5, 0))).getBlock());
                else dry.remove(k);
            }
        if (at % 10 == 0 && at <= 0 || at % 100 == 0) stand();
        if (at <= 0 || at % LOOK != 0) return;
        look();
        if (at < STAY) return;
        tell();
        next();
    }

    private void look() {
        Map<String, Integer> now = new HashMap<>();
        for (Mob m : end.getEntitiesOfClass(Mob.class, new AABB(watcher.blockPosition()).inflate(ABOUT), Mob::isAlive)) {
            String type = m.getType().toShortString();
            Tally t = tallies.computeIfAbsent(type, k -> new Tally());
            now.merge(type, 1, Integer::sum);
            Seen s = seen.get(m);
            if (s == null) {
                seen.put(m, s = new Seen());
                s.type = type;
                s.last = m.position();
                s.since = at;
                s.before = m.position();
                t.came++;
            }
            s.far = m.distanceTo(watcher);
            s.inSight = watcher.hasLineOfSight(m);
            s.watched = io.github.rowena151.endoverhaul.entity.InSight.of(m);
            if (s.far <= SIGHT && s.inSight && t.first < 0) t.first = at;
            t.way += m.position().distanceTo(s.before);
            s.before = m.position();
            String does = doing(m);
            t.looks++;
            t.goals.merge(does, 1, Integer::sum);
            if (m.position().distanceTo(s.last) > 0.6 || m.getPose() == net.minecraft.world.entity.Pose.SITTING) {
                s.last = m.position();
                s.since = at;
            } else if (!s.stuck && at - s.since > STILL) {
                s.stuck = true;
                t.stuck++;
                EndOverhaul.LOGGER.info("DEEPWATCH still for {} ticks: {} at {} ({}), {}{}", STILL, type, m.blockPosition().toShortString(), end.getBlockState(m.blockPosition()).getBlock(), does, m.isInWall() ? ", in rock" : "");
            }
        }
        now.forEach((type, n) -> {
            Tally t = tallies.get(type);
            t.sum += n;
            t.most = Math.max(t.most, n);
        });
        for (var it = seen.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Mob m = e.getKey();
            if (m.isAlive() && !m.isRemoved()) continue;
            Tally t = tallies.get(e.getValue().type);
            if (!m.isDeadOrDying() && e.getValue().watched) t.vanished++;
            t.left.merge(m.isDeadOrDying() ? "died of " + deaths.get(m) : String.valueOf(m.getRemovalReason()), 1, Integer::sum);
            it.remove();
        }
    }

    /** The goals it is busy with, bar those that only look. */
    private static String doing(Mob m) {
        if (m.getPose() == net.minecraft.world.entity.Pose.SITTING) return "asleep";
        Set<String> out = new HashSet<>();
        m.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).forEach(g -> {
            String n = g.getGoal().getClass().getName();
            n = n.substring(n.lastIndexOf('.') + 1);
            if (!n.startsWith("LookAt") && !n.startsWith("RandomLook") && !n.equals("FloatGoal")) out.add(n);
        });
        if (m instanceof net.minecraft.world.entity.animal.frog.Frog f) return f.getPose() + (f.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET) ? " walking" : "");
        return out.isEmpty() ? m.getDeltaMovement().horizontalDistanceSqr() > 0.0004 ? "moves" : "nothing" : String.join("+", new java.util.TreeSet<>(out));
    }

    private void tell() {
        Spot s = spots.get(spot);
        int looks = STAY / LOOK;
        visits.merge(s.biome(), 1, Integer::sum);
        boolean any = false;
        for (var e : tallies.entrySet()) {
            Tally t = e.getValue();
            any |= t.first >= 0;
            StringBuilder goals = new StringBuilder();
            t.goals.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(9).forEach(g -> goals.append(' ').append(g.getKey()).append(' ').append(100 * g.getValue() / t.looks).append('%'));
            EndOverhaul.LOGGER.info("DEEPWATCH {} {} {}: seen after {}, {} on average, {} at most, {} came, {} stuck, {} vanished in sight, {} blocks a minute; left {}; does{}", s.biome(), BlockPos.containing(watcher.position()).toShortString(), e.getKey(), t.first,
                    String.format(Locale.ROOT, "%.1f", t.sum / (double) looks), t.most, t.came, t.stuck, t.vanished,
                    String.format(Locale.ROOT, "%.1f", t.way / t.looks * 1200 / LOOK), t.left, goals);
        }
        if (any) met.merge(s.biome(), 1, Integer::sum);
        EndOverhaul.LOGGER.info("DEEPWATCH {} {}: {} kinds about, blows on the player {}", s.biome(), BlockPos.containing(watcher.position()).toShortString(), tallies.size(), hurt);
    }

    private void finish() {
        over = true;
        List<String> empty = new ArrayList<>();
        for (String b : visits.keySet()) if (!met.containsKey(b)) empty.add(b);
        EndOverhaul.LOGGER.info("DEEPWATCH anything in sight, by biome: {} of {}", met, visits);
        if (empty.isEmpty() && !visits.isEmpty()) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: deepwatch");
        } else EndOverhaul.LOGGER.error("SMOKE FAIL: deepwatch: nobody to be seen in {}", empty);
        server.halt(false);
    }
}
