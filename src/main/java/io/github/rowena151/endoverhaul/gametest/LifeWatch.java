package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.PreySpawner;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Do the small creatures really live where they should: Scutters and Chorus Moths round the First's wells, Scutters on the Ribbons? {@code ./gradlew runSmokeTest -PsmokeOnly=lifewatch} (a few
 * minutes): a player stands by each of the {@link #WELLS} nearest wells and on {@link #STRIPS} Ribbons for {@link #STAY} ticks of a server that runs as
 * fast as it can, and the log tells how soon each kind came by itself, how much of the time some were about, what they sat
 * on and how each one left. Fails if a kind came to none of the wells, or no Scutter to the Ribbons.
 */
final class LifeWatch {
    private static final int WELLS = 4, STRIPS = 2, STAY = 12000, LOOK = 100, LOAD = 200;
    private static final PreySpawner.Kind[] KINDS = {PreySpawner.Kind.SCUTTER, PreySpawner.Kind.CHORUS_MOTH};

    private final MinecraftServer server;
    private final ServerLevel end;
    private final EmbeddedChannel wire;
    private final ServerPlayer watcher;
    private final Runnable passed;
    private final List<Spot> spots = new ArrayList<>();
    private final Map<String, Integer> cameTo = new TreeMap<>();
    private int spot = -1, at, looks;
    private final Map<PreySpawner.Kind, Integer> first = new EnumMap<>(PreySpawner.Kind.class), about = new EnumMap<>(PreySpawner.Kind.class), sum = new EnumMap<>(PreySpawner.Kind.class);
    private final Map<Mob, String> seen = new HashMap<>();
    private final Map<String, Integer> doing = new TreeMap<>(), left = new TreeMap<>();
    private final Map<Mob, String> deaths = new java.util.WeakHashMap<>();
    private boolean over;

    /** Where the watcher stands, and which kinds should come there. */
    private record Spot(String what, int x, int z, List<PreySpawner.Kind> kinds) {}

    private LifeWatch(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        for (var s : EndLattice.wells(end.getSeed()).near(0, 0, 12000)) if (spots.size() < WELLS && io.github.rowena151.endoverhaul.first.Wells.stands(end, s)) spots.add(new Spot("well", s.x() + 12, s.z() + 12, List.of(KINDS)));
        int strips = 0, lastX = 0, lastZ = 0;
        var l = EndLattice.forSeed(end.getSeed());
        int[] ribbon = VerticalTerrainSmoke.ribbonSpot(l);
        if (ribbon != null) for (var f : io.github.rowena151.endoverhaul.worldgen.RibbonEdgeFeature.fins(l, ribbon[0], ribbon[1], 80)) { // on the downwind side of a fin
            int[] foot = f.shape().footEnds()[1];
            int x = f.x() + 2 * foot[0], z = f.z() + 2 * foot[1];
            if (strips >= STRIPS || strips > 0 && Math.hypot(x - lastX, z - lastZ) < 200) continue;
            end.getChunk(x >> 4, z >> 4);
            if (io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z) < f.y() - 3) continue;
            strips++;
            spots.add(new Spot("ribbon", lastX = x, lastZ = z, List.of(PreySpawner.Kind.SCUTTER)));
        }
        var sees = new net.minecraft.server.level.ClientInformation("en_us", 12, net.minecraft.world.entity.player.ChatVisiblity.FULL, true, 0,
                net.minecraft.world.entity.player.Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new net.minecraft.server.network.CommonListenerCookie(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "life_watcher"), 0, sees, false);
        watcher = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        wire = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, watcher, cookie);
        watcher.setGameMode(GameType.CREATIVE);
        next();
    }

    static void start(MinecraftServer server, Runnable passed) {
        LifeWatch w = new LifeWatch(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> w.tick());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getEntity() instanceof Mob m && w.seen.containsKey(m)) w.deaths.put(m, e.getSource().getMsgId() + (e.getSource().getEntity() == null ? "" : " by " + e.getSource().getEntity().getType().toShortString()));
        });
        server.tickRateManager().requestGameToSprint((WELLS + STRIPS) * (STAY + LOAD) + 1000);
    }

    private void next() {
        spot++;
        at = -LOAD;
        looks = 0;
        for (var m : List.of(first, about, sum)) m.clear();
        for (var m : List.of(doing, left)) m.clear();
        seen.clear();
        if (spot >= spots.size()) return;
        var s = spots.get(spot);
        end.getChunk(s.x() >> 4, s.z() >> 4);
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, s.x(), s.z());
        watcher.teleportTo(end, s.x() + 0.5, y, s.z() + 0.5, 0, 0);
        end.getChunkSource().move(watcher);
        watcher.hasChangedDimension();
    }

    private void tick() {
        if (over) return;
        wire.releaseOutbound(); // no client reads them
        watcher.doTick();
        watcher.connection.chunkSender.onChunkBatchReceivedByClient(64);
        if (at == 0 && !end.isPositionEntityTicking(watcher.blockPosition())) at = -1; // until the land round the watcher ticks
        if (++at < 0 || at % LOOK != 0) return;
        look();
        if (at < STAY) return;
        tell();
        next();
        if (spot >= spots.size()) finish();
    }

    private void look() {
        looks++;
        for (var k : KINDS) {
            var type = k == PreySpawner.Kind.SCUTTER ? io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get() : io.github.rowena151.endoverhaul.registry.ModPrey.CHORUS_MOTH.get();
            List<Mob> now = new ArrayList<>(end.getEntities(type, new AABB(watcher.blockPosition()).inflate(64, 80, 64), e -> e.isAlive()));
            if (!now.isEmpty()) {
                first.putIfAbsent(k, at);
                about.merge(k, 1, Integer::sum);
            }
            sum.merge(k, now.size(), Integer::sum);
            for (Mob m : now) {
                seen.put(m, k.name());
                doing.merge(k.name() + " " + doing(m), 1, Integer::sum);
            }
        }
        for (var it = seen.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Mob m = e.getKey();
            if (m.isAlive() && !m.isRemoved()) continue;
            left.merge(e.getValue() + " " + (m.isDeadOrDying() ? "died of " + deaths.get(m) : String.valueOf(m.getRemovalReason())), 1, Integer::sum);
            it.remove();
        }
    }

    private String doing(Mob m) {
        String pose = m.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING ? "asleep" : null;
        if (m instanceof ChorusMoth moth) {
            if (moth.resting()) return (pose == null ? "sits" : pose) + " on " + end.getBlockState(BlockPos.containing(m.position().add(0, -0.5, 0))).getBlock().getDescriptionId().replaceAll(".*\\.", "");
            return "flies";
        }
        if (pose != null) return pose;
        return m.onGround() ? m.getNavigation().isInProgress() ? "walks" : "stands" : "off the ground";
    }

    private void tell() {
        var s = spots.get(spot);
        for (var k : KINDS) {
            if (first.containsKey(k)) cameTo.merge(s.what() + " " + k, 1, Integer::sum);
            EndOverhaul.LOGGER.info("LIFEWATCH {} {},{} {}: first after {} ticks, about {}% of the time, {} on average", s.what(), s.x(), s.z(), k, first.getOrDefault(k, -1), 100 * about.getOrDefault(k, 0) / looks,
                    String.format("%.1f", sum.getOrDefault(k, 0) / (double) looks));
        }
        EndOverhaul.LOGGER.info("LIFEWATCH {} {},{} seen doing {}; left by {}", s.what(), s.x(), s.z(), doing, left);
    }

    private void finish() {
        over = true;
        String wrong = null;
        for (var s : spots) for (var k : s.kinds()) if (!cameTo.containsKey(s.what() + " " + k)) wrong = "no " + k + " came to any " + s.what();
        if (wrong == null) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: lifewatch: came to {}", cameTo);
        } else EndOverhaul.LOGGER.error("SMOKE FAIL: lifewatch: {}", wrong);
        server.halt(false);
    }
}
