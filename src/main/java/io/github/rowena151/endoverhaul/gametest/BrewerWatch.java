package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Does a player meet End Brewers and Ingestors? {@code ./gradlew runSmokeTest -PsmokeOnly=brewerwatch} (about three minutes): a player
 * walks three minutes of game time round each of several spots in every biome they live in, on a server that runs as fast as it can.
 * The log tells how soon a Brewer was in plain sight, how many there were and how they left, and how many of the
 * nearest End Cities have a Brewer's cage. Fails if too few of the visits to a biome met one.
 */
final class BrewerWatch {
    private static final int VISITS = 4, STAY = 3600, STEP = 10, LOAD = 200, CITIES = 12;
    /** How far off one still counts as met, if nothing hides it. */
    private static final double SIGHT = 40, RADIUS = 36, WALK = 4.3 / 20;

    private static final String ROOST = "ROOST";

    private record Spot(String zone, int x, int z) {}

    private final MinecraftServer server;
    private final ServerLevel end;
    private final EmbeddedChannel wire;
    private final ServerPlayer walker;
    private final Runnable passed;
    private final List<Spot> spots = new ArrayList<>();
    private final Map<String, int[]> met = new TreeMap<>();
    private final Set<EndBrewer> seen = new HashSet<>();
    private final Map<EndBrewer, Integer> about = new HashMap<>();
    private int spot = -1, at, firstSight, ingestors, most;
    private boolean over;

    private BrewerWatch(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        var l = EndLattice.forSeed(end.getSeed());
        for (var zone : List.of(EndZones.Zone.GROVE, EndZones.Zone.MUSHROOM, EndZones.Zone.FEN)) find(l, zone);
        // Ingestors grow near the Roost of a dragon some days old.
        ((net.minecraft.world.level.storage.ServerLevelData) server.getWorldData().overworldData()).setGameTime(24000L * (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.ingestorWildDays() + 1));
        for (int i = 0; i < 2; i++) {
            var c = l.cluster(i, 0);
            double e = l.settings().endScale();
            var d = Domains.activeAt(end, c.centerX() * e, c.centerZ() * e);
            if (d == null) continue;
            int[] perch = Domains.perch(end, d);
            spots.add(new Spot(ROOST, perch[0] + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.roostRadius() + 30, perch[1]));
        }
        var sees = new net.minecraft.server.level.ClientInformation("en_us", 12, net.minecraft.world.entity.player.ChatVisiblity.FULL, true, 0,
                net.minecraft.world.entity.player.Player.DEFAULT_MAIN_HAND, false, false);
        var cookie = new net.minecraft.server.network.CommonListenerCookie(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "brewer_watcher"), 0, sees, false);
        walker = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        wire = new EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, walker, cookie);
        walker.setGameMode(GameType.CREATIVE);
        walker.setNoGravity(true);
        cities(l);
        next();
    }

    static void start(MinecraftServer server, Runnable passed) {
        BrewerWatch w = new BrewerWatch(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> w.tick());
        server.tickRateManager().requestGameToSprint(w.spots.size() * (STAY + LOAD) + 2000);
    }

    /** The nearest patches of {@code zone} that are mostly land, well apart; a fen only where it is alive. */
    private void find(ClusterLattice l, EndZones.Zone zone) {
        List<Spot> here = new ArrayList<>();
        for (int r = 256; r <= 24000 && here.size() < VISITS; r += 96) {
            int n = (int) (2 * Math.PI * r / 96);
            for (int k = 0; k < n && here.size() < VISITS; k++) {
                double a = k * 2 * Math.PI / n;
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                if (EndBiomes.zone(l, x, z) != zone || here.stream().anyMatch(s -> Math.hypot(s.x() - x, s.z() - z) < 500)) continue;
                if (zone == EndZones.Zone.FEN && Domains.life(end, x, z) < io.github.rowena151.endoverhaul.config.FenConfig.aliveLife()) continue;
                int land = 0;
                for (int i = 0; i < 8; i++)
                    if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x + (int) (Math.cos(i * Math.PI / 4) * RADIUS), z + (int) (Math.sin(i * Math.PI / 4) * RADIUS), new double[1]) > 0) land++;
                if (land >= 6) here.add(new Spot(zone.name(), x, z));
            }
        }
        spots.addAll(here);
    }

    /** How many of the nearest End Cities hold a Brewer's cage, with every chunk of them made. */
    private void cities(ClusterLattice l) {
        var city = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(BuiltinStructures.END_CITY);
        Set<BlockPos> known = new HashSet<>();
        int ships = 0, with = 0, cages = 0, met = 0;
        for (int n = 0; n < 80 && known.size() < CITIES; n++) {
            double a = n * 2.4, far = 1200 + 220 * n;
            var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, HolderSet.direct(city), BlockPos.containing(Math.cos(a) * far, 64, Math.sin(a) * far), 24, false);
            if (found == null || !known.add(found.getFirst())) continue;
            BlockPos p = found.getFirst();
            var start = end.structureManager().getStartForStructure(SectionPos.of(p), city.value(), end.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS));
            if (start == null) continue;
            int here = 0;
            boolean ship = false;
            for (var piece : start.getPieces()) {
                if (!(piece instanceof CityPiece) || !(piece instanceof io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor t)) continue;
                ship |= t.endoverhaul$templateName().equals("ship");
                if (!t.endoverhaul$templateName().equals("ship") && !t.endoverhaul$templateName().equals("third_floor_1")) continue;
                var box = piece.getBoundingBox();
                for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) end.getChunk(x, z);
                for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                    if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModBrewer.BREWER_CAGE.get())) {
                        here++;
                        met += end.getEntitiesOfClass(EndBrewer.class, new AABB(q).inflate(1)).isEmpty() ? 0 : 1;
                    }
            }
            if (ship) ships++;
            if (here > 0) with++;
            cages += here;
        }
        EndOverhaul.LOGGER.info("BREWERWATCH {} End Cities: {} with a ship, {} with a Brewer's cage, {} cages in all, {} with a Brewer in or by it", known.size(), ships, with, cages, met);
    }

    private void next() {
        spot++;
        at = -LOAD;
        firstSight = -1;
        ingestors = most = 0;
        seen.clear();
        about.clear();
        if (spot < spots.size()) stand(0);
    }

    /** Where the walk has come to after {@code t} ticks: round the spot, on the ground where there is any. */
    private void stand(int t) {
        var s = spots.get(spot);
        double a = t * WALK / RADIUS, x = s.x() + Math.cos(a) * RADIUS, z = s.z() + Math.sin(a) * RADIUS;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        end.getChunk(bx >> 4, bz >> 4);
        int y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        if (y < 20) y = Math.max(60, walker.getBlockY());
        if (t == 0) {
            walker.teleportTo(end, x, y, z, 0, 0);
            walker.hasChangedDimension();
        } else walker.absMoveTo(x, y, z, 0, 0);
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
        if (++at % STEP != 0) return;
        stand(Math.max(0, at)); // on the first spot until its land is made, so that it does not fall
        if (at <= 0) return;
        int now = 0;
        for (EndBrewer b : end.getEntitiesOfClass(EndBrewer.class, new AABB(walker.blockPosition()).inflate(64), EndBrewer::isAlive)) {
            now++;
            if (about.putIfAbsent(b, at) == null && b instanceof Ingestor) ingestors++;
            if (b.distanceTo(walker) > SIGHT || !walker.hasLineOfSight(b)) continue;
            seen.add(b);
            if (firstSight < 0) firstSight = at;
        }
        most = Math.max(most, now);
        if (at < STAY) return;
        var s = spots.get(spot);
        int[] m = met.computeIfAbsent(s.zone(), k -> new int[2]);
        m[0]++;
        if (firstSight >= 0) m[1]++;
        long gone = about.keySet().stream().filter(EndBrewer::isRemoved).count();
        EndOverhaul.LOGGER.info("BREWERWATCH {} {},{} life {}: in plain sight after {} ticks, {} seen of {} about ({} Ingestors, {} left again), {} at once at most", s.zone(), s.x(), s.z(),
                String.format(Locale.ROOT, "%.2f", Domains.life(end, s.x(), s.z())), firstSight, seen.size(), about.size(), ingestors, gone, most);
        next();
    }

    private void finish() {
        over = true;
        String wrong = null;
        for (var e : met.entrySet()) {
            EndOverhaul.LOGGER.info("BREWERWATCH {}: met on {} of {} walks", e.getKey(), e.getValue()[1], e.getValue()[0]);
            if (!e.getKey().equals(ROOST) && e.getValue()[1] * 3 < e.getValue()[0]) wrong = "met on only " + e.getValue()[1] + " of " + e.getValue()[0] + " walks in " + e.getKey();
        }
        if (met.size() < 4) wrong = "walks in only " + met.keySet();
        if (wrong == null) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: brewerwatch");
        } else EndOverhaul.LOGGER.error("SMOKE FAIL: brewerwatch: {}", wrong);
        server.halt(false);
    }
}
