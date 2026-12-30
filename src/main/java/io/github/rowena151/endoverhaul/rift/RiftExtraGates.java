package io.github.rowena151.endoverhaul.rift;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import io.github.rowena151.endoverhaul.sky.SkySync;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * A satellite's extra Rift Gates ({@link RiftExtras}) in the world: their plans (cached, thread safe, from the lattice
 * and the island density only, so world generation may ask on any thread), the halves world generation sets, finding a
 * half again, the far half of a target gate set at its structure (and of a Well gate on its well's rim) the first time
 * it is wanted, and the gates' stars.
 */
public final class RiftExtraGates {
    private RiftExtraGates() {}

    private static final int CACHE_MAX = 16384;

    private record Key(long seed, long cell, int index) {}

    private static final ConcurrentHashMap<Key, List<RiftExtras.Extra>> PLANS = new ConcurrentHashMap<>();

    public static void register() {
        SkySync.addSource(new SkySync.StarSource() {
            @Override
            public List<SkyGraph.Placed> stars(MinecraftServer server) {
                return RiftExtraGates.stars(server);
            }

            @Override
            public List<SkyGraph.Placed> planned(MinecraftServer server, List<Cluster> clusters) {
                return RiftExtraGates.planned(server, clusters);
            }
        });
    }

    /**
     * Ground at End (x, z) and round it, as the island density has it (no level access): at least
     * {@code riftExtras.landSolid} high (a little more than a sliver of rock).
     */
    public static RiftExtras.Land land(ClusterLattice l) {
        float solid = EndOverhaulConfig.riftExtraLandSolid();
        return (x, z) -> {
            if (ClusterIslandsDensity.heightWithoutCauseways(l, x, z) < solid) return false; // never a causeway stone
            for (int[] d : new int[][] {{8, 0}, {-8, 0}, {0, 8}, {0, -8}}) if (ClusterIslandsDensity.heightWithoutCauseways(l, x + d[0], z + d[1]) <= 0) return false;
            return true;
        };
    }

    /** Off the First's wells (by {@code riftExtras.wellClearance}). */
    public static RiftExtras.Clear clear(ClusterLattice l) {
        int w = EndOverhaulConfig.riftExtraWellClearance();
        return (x, z) -> w <= 0 || io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l).near(x, z, w).isEmpty();
    }

    /** Satellite {@code s}'s extra gates (empty when they are turned off). */
    public static List<RiftExtras.Extra> plan(ClusterLattice l, Satellite s) {
        if (!EndOverhaulConfig.riftExtras()) return List.of();
        Key k = new Key(l.seed(), s.cell().key(), s.index());
        List<RiftExtras.Extra> p = PLANS.get(k);
        if (p != null) return p;
        if (PLANS.size() > CACHE_MAX) PLANS.clear();
        p = List.copyOf(RiftExtras.plan(l, s, EndOverhaulConfig.riftExtraSettings(), land(l), clear(l)));
        PLANS.put(k, p);
        return p;
    }

    /** The extra gate a ref names, or null. */
    public static RiftExtras.Extra fromRef(ClusterLattice l, String ref) {
        Satellite s = RiftExtras.satellite(l, ref);
        if (s == null) return null;
        int n = RiftExtras.number(ref);
        for (RiftExtras.Extra x : plan(l, s)) if (x.n() == n) return x;
        return null;
    }

    /** Every extra gate whose far half (of a shrine or crypt) lies in End chunk (cx, cz). */
    public static List<RiftExtras.Extra> farIn(ClusterLattice l, int cx, int cz) {
        int e = l.settings().endScale();
        List<RiftExtras.Extra> out = new ArrayList<>();
        for (Cluster c : l.clustersAround((cx * 16 + 8) / (double) e, (cz * 16 + 8) / (double) e, 1))
            for (Satellite s : c.satellites())
                for (RiftExtras.Extra x : plan(l, s))
                    if (!x.kind().setOnUse() && x.farX() >> 4 == cx && x.farZ() >> 4 == cz) out.add(x);
        return out;
    }

    /** Blocks round a far half that its waystone, shrine or crypt takes up, and a trial dungeon's court and entrance room. */
    private static final int OUTPOST = 12, COURT = 28;

    /** Forgets the plans, which keep off the wells ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        PLANS.clear();
    }

    /** Blocks round a dungeon's far half its ground may take: its halls' court, or an open arena, whose middle lies past the gate. */
    private static int dungeonReach() {
        int r = io.github.rowena151.endoverhaul.config.DungeonConfig.islandRadius();
        return Math.max(COURT, r - 2 + io.github.rowena151.endoverhaul.structure.DungeonIslandPiece.reach(r));
    }

    /** Whether any of these boxes (a structure's pieces) reaches onto a rift outpost's ground. From the seed alone. */
    public static boolean meets(long seed, List<net.minecraft.world.level.levelgen.structure.BoundingBox> boxes) {
        if (boxes.isEmpty()) return false;
        ClusterLattice l = io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(seed);
        double e = l.settings().endScale();
        int dungeon = dungeonReach();
        var at = boxes.get(0).getCenter();
        for (Cluster c : l.clustersAround(at.getX() / e, at.getZ() / e, 1))
            for (Satellite s : c.satellites())
                for (RiftExtras.Extra x : plan(l, s)) {
                    if (x.kind().setOnUse()) continue;
                    int r = x.kind() == RiftExtras.Kind.DUNGEON ? dungeon : OUTPOST;
                    for (var b : boxes) if (b.intersects(x.farX() - r, x.farZ() - r, x.farX() + r, x.farZ() + r)) return true;
                }
        return false;
    }

    /**
     * Sets a half of {@code x} at {@code p} during world generation: asleep, its block entity carrying the
     * pair, side and the gate's ref, so the registry learns of it the first time it is touched.
     */
    public static void setHalf(LevelAccessor level, BlockPos p, RiftExtras.Extra x, long seed, int side) {
        level.setBlock(p, asleep(), 2);
        if (level.getBlockEntity(p) instanceof RiftGateBlockEntity be) {
            be.set(x.pair(seed), side, null);
            be.setExtra(x.ref());
        }
    }

    /** A satellite's extra gate as it is set: asleep until somebody gets to its far end (docs/06), unless that rule is off. */
    public static net.minecraft.world.level.block.state.BlockState asleep() {
        return ModRift.RIFT_GATE.get().defaultBlockState().setValue(RiftGateBlock.ASLEEP, io.github.rowena151.endoverhaul.config.TravelConfig.onlyKnown());
    }

    // ---- finding a half ----

    /**
     * Where the half on {@code side} of extra pair {@code pair} stands, found where generation put it (and noted in
     * the registry); for a target gate's far half, set at its structure first. Empty if it cannot be found.
     */
    static Optional<BlockPos> find(MinecraftServer server, RiftNetwork.Pair pair, int side) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null || pair.extra() == null || pair.half(side).moved()) return Optional.empty();
        ClusterLattice l = EndLattice.get(server);
        RiftExtras.Extra x = fromRef(l, pair.extra());
        if (x == null) return Optional.empty();
        BlockPos found;
        if (side == 1 && x.kind() == RiftExtras.Kind.TARGET) found = placeAtTarget(end, x, pair.id());
        else if (side == 1 && x.kind() == RiftExtras.Kind.WELL) found = placeAtWell(end, x, pair.id());
        else {
            int[] xz = x.half(side);
            found = RiftGates.scanColumn(end, xz[0], xz[1], pair.id());
        }
        if (found == null) return Optional.empty();
        RiftRegistry.edit(server, n -> {
            n.notePlaced(pair.id(), side, RiftRegistry.place(end, found));
            return null;
        });
        return Optional.of(found);
    }

    /**
     * Whether a mob stepping onto the half opposite {@code side} of {@code pair} should not try to cross: that half is a
     * target or Well gate's far half that has not been set yet (setting it is a player's job, not a wandering mob's).
     */
    public static boolean farTargetUnset(MinecraftServer server, RiftNetwork.Pair pair, int side) {
        if (side != 1 || pair.extra() == null || pair.half(1).placed() != null) return false;
        RiftExtras.Extra x = fromRef(EndLattice.get(server), pair.extra());
        return x != null && x.kind().setOnUse();
    }

    /** What a Well gate's saved lookup names as its "structure": the First well whose site lies in the saved chunk. */
    static final String WELL_MARK = "endoverhaul:first_well";

    /**
     * Sets the far half of Well gate {@code x} (w5: the way out of the domain) on the rim of the standing First well
     * nearest its planned far point, within {@code riftExtras.wellSearch} (seeded sites only, {@link FirstSites#standing}:
     * no chunk is touched to find it). The well is looked up once and saved ({@link RiftRegistry.Target}); a miss is saved
     * too and looked up again only after {@code riftExtras.targetRetryTicks}. Null when there is none.
     */
    static BlockPos placeAtWell(ServerLevel end, RiftExtras.Extra x, UUID pair) {
        MinecraftServer server = end.getServer();
        long now = end.getGameTime();
        RiftRegistry.Target t = RiftRegistry.target(server, x.ref());
        if (t == null || (!t.found() && now >= t.retryAt())) {
            t = lookUpWell(EndLattice.get(server), x, now);
            RiftRegistry.noteTarget(server, x.ref(), t);
        }
        if (!t.found()) return null;
        var site = EndLattice.wells(end.getSeed()).siteInChunk(t.chunkX(), t.chunkZ()).orElse(null);
        if (site == null) return giveUp(server, x, "no well site at chunk " + t.chunkX() + ", " + t.chunkZ(), now);
        end.getChunk(site.chunkX(), site.chunkZ(), ChunkStatus.FULL, true);
        BlockPos heart = null;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int y = end.getMaxBuildHeight() - 1; y >= end.getMinBuildHeight() && heart == null; y--)
            if (end.getBlockState(q.set(site.x(), y, site.z())).is(io.github.rowena151.endoverhaul.registry.ModFirst.WELL_HEART.get())) heart = q.immutable();
        if (heart == null) return giveUp(server, x, "no Well Heart at " + site.x() + ", " + site.z(), now);
        BlockPos p = setAtWell(end, heart, x, pair);
        if (p == null) return giveUp(server, x, "no room on the rim of the well at " + heart, now);
        EndOverhaul.LOGGER.debug("Well gate {} set its far half at {} (Heart {})", x.ref(), p, heart);
        return p;
    }

    /** The standing well nearest {@code x}'s planned far point within {@code riftExtras.wellSearch}, as a saved lookup (or a miss). */
    static RiftRegistry.Target lookUpWell(ClusterLattice l, RiftExtras.Extra x, long now) {
        var wells = io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l);
        for (var s : wells.near(x.farX(), x.farZ(), EndOverhaulConfig.riftExtraWellSearch()))
            if (io.github.rowena151.endoverhaul.worldgen.FirstSites.standing(l, s.ri(), s.rj()).isPresent()) {
                EndOverhaul.LOGGER.info("Well gate {} leads to the First well at {}, {} ({} blocks from its planned far end)", x.ref(), s.x(), s.z(),
                        (int) s.distance(x.farX(), x.farZ()));
                return new RiftRegistry.Target(WELL_MARK, s.chunkX(), s.chunkZ(), 0);
            }
        EndOverhaul.LOGGER.warn("Well gate {}: no standing First well within {} blocks of {}, {}; trying again in {} ticks", x.ref(),
                EndOverhaulConfig.riftExtraWellSearch(), x.farX(), x.farZ(), EndOverhaulConfig.riftExtraTargetRetry());
        return RiftRegistry.Target.miss(now + EndOverhaulConfig.riftExtraTargetRetry());
    }

    /**
     * Sets {@code x}'s far half (pair {@code pair}, side 1) beside the Well Heart at {@code heart}: on the rim,
     * {@code firstWells.entryLandDistance} out on the side facing the satellite's waystone, else the next side round (four
     * in all), on the ground and never in the 3x3 basin. One already standing there for the pair is found again. Null
     * when no side has room.
     */
    public static BlockPos setAtWell(ServerLevel level, BlockPos heart, RiftExtras.Extra x, UUID pair) {
        double dx = x.nearX() - heart.getX() - 0.5, dz = x.nearZ() - heart.getZ() - 0.5, len = Math.hypot(dx, dz);
        if (len < 2) {
            dx = 1;
            dz = 0;
        } else {
            dx /= len;
            dz /= len;
        }
        int d = Math.max(2, io.github.rowena151.endoverhaul.config.WellEntryConfig.landDistance());
        List<int[]> cols = new ArrayList<>();
        for (int turn = 0; turn < 4; turn++) {
            double rx = turn % 2 == 0 ? dx : -dz, rz = turn % 2 == 0 ? dz : dx;
            if (turn >= 2) {
                rx = -rx;
                rz = -rz;
            }
            int cx = (int) Math.floor(heart.getX() + 0.5 + rx * d), cz = (int) Math.floor(heart.getZ() + 0.5 + rz * d);
            if (Math.abs(cx - heart.getX()) <= 1 && Math.abs(cz - heart.getZ()) <= 1) continue; // never in the basin
            cols.add(new int[] {cx, cz});
        }
        int reach = 6;
        for (int[] c : cols)
            for (int y = heart.getY() - reach; y <= heart.getY() + reach; y++) {
                BlockPos p = new BlockPos(c[0], y, c[1]);
                if (level.getBlockEntity(p) instanceof RiftGateBlockEntity be && pair.equals(be.pair())) return p;
            }
        for (int[] c : cols)
            // Down from over the rim to the column's first block: the gate stands on it, if it is a floor.
            for (int y = heart.getY() + reach; y >= heart.getY() - reach; y--) {
                BlockPos ground = new BlockPos(c[0], y, c[1]);
                var g = level.getBlockState(ground);
                if (g.isAir()) continue;
                if (y == heart.getY() + reach || !g.getFluidState().isEmpty() || !g.isFaceSturdy(level, ground, Direction.UP)) break; // buried, or no floor
                BlockPos p = ground.above();
                level.setBlock(p, asleep(), Block.UPDATE_ALL);
                if (level.getBlockEntity(p) instanceof RiftGateBlockEntity be) {
                    be.set(pair, 1, null);
                    be.setExtra(x.ref());
                }
                return p;
            }
        return null;
    }

    /**
     * Sets the far half of target gate {@code x} at the nearest {@code #endoverhaul:rift_gate_targets} structure to its
     * planned far point: beside where the Keeper's dungeon receives travellers (its corridor), or on the ground at the
     * middle of any other target. The structure is looked up once and saved ({@link RiftRegistry.Target}); a miss is
     * saved too and looked up again only after {@code riftExtras.targetRetryTicks}. Null when there is none.
     */
    static BlockPos placeAtTarget(ServerLevel end, RiftExtras.Extra x, UUID pair) {
        MinecraftServer server = end.getServer();
        long now = end.getGameTime();
        RiftRegistry.Target t = RiftRegistry.target(server, x.ref());
        if (t == null || (!t.found() && now >= t.retryAt())) {
            t = lookUpTarget(end, x, now);
            RiftRegistry.noteTarget(server, x.ref(), t);
        }
        if (!t.found()) return null;
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolder(net.minecraft.resources.ResourceLocation.parse(t.structure())).orElse(null);
        if (holder == null) return giveUp(server, x, "its structure " + t.structure() + " is gone", now);
        ChunkAccess chunk = end.getChunk(t.chunkX(), t.chunkZ(), ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
        if (start == null || !start.isValid()) return giveUp(server, x, "no start at chunk " + t.chunkX() + ", " + t.chunkZ(), now);
        BlockPos arrive = KeeperDungeonStructure.arrival(start).orElse(null);
        List<BlockPos> spots = new ArrayList<>();
        if (arrive != null) {
            int want = EndOverhaulConfig.riftExtraArrivalSpots();
            for (int k = 0; spots.size() < want; k++)
                for (Direction d : new Direction[] {Direction.WEST, Direction.EAST})
                    if (spots.size() < want) spots.add(arrive.relative(d).south(k));
        } else {
            var bb = start.getBoundingBox();
            int cx = bb.getCenter().getX(), cz = bb.getCenter().getZ();
            end.getChunk(cx >> 4, cz >> 4, ChunkStatus.FULL, true);
            spots.add(new BlockPos(cx, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz) + 1, cz));
        }
        for (BlockPos p : spots) {
            end.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.FULL, true);
            if (end.getBlockEntity(p) instanceof RiftGateBlockEntity be && pair.equals(be.pair())) return p;
        }
        for (BlockPos p : spots) {
            if (!end.getBlockState(p).isAir() || end.getBlockState(p.below()).isAir()) continue;
            end.setBlock(p, asleep(), Block.UPDATE_ALL);
            if (end.getBlockEntity(p) instanceof RiftGateBlockEntity be) {
                be.set(pair, 1, null);
                be.setExtra(x.ref());
            }
            EndOverhaul.LOGGER.debug("Extra Rift Gate {} set its far half at {} {}", x.ref(), t.structure(), p);
            return p;
        }
        return giveUp(server, x, "no room for its far half (arrival " + arrive + ")", now);
    }

    /**
     * The Keeper's and Well gates of the clusters round End (x, z) whose near half somebody has been to and whose far half is not set yet,
     * registered as if touched.
     */
    private static List<RiftNetwork.Pair> waiting(ServerLevel end, RiftExtras.Kind kind, double x, double z) {
        MinecraftServer server = end.getServer();
        if (!EndOverhaulConfig.riftExtras()) return List.of();
        boolean rule = io.github.rowena151.endoverhaul.config.TravelConfig.onlyKnown(); // off, a gate sets its far half itself, on use
        ClusterLattice l = EndLattice.get(server);
        double e = l.settings().endScale();
        var lore = io.github.rowena151.endoverhaul.sky.SkyLore.get(server);
        double reach = (kind == RiftExtras.Kind.WELL ? EndOverhaulConfig.riftExtraWellSearch() : EndOverhaulConfig.riftExtraTargetSearch()) + 256;
        List<RiftNetwork.Pair> out = new ArrayList<>();
        for (Cluster c : l.clustersAround(x / e, z / e, 1))
            for (Satellite s : c.satellites())
                for (RiftExtras.Extra g : plan(l, s)) {
                    if (!rule || g.kind() != kind) continue;
                    if (Math.hypot(g.farX() - x, g.farZ() - z) > reach) continue; // never this one: no lookup for it
                    UUID id = g.pair(l.seed());
                    RiftNetwork.Pair p = RiftRegistry.network(server).pair(id).orElse(null);
                    if (p != null && (p.half(1).placed() != null || p.half(1).moved())) continue;
                    if (p == null && !lore.visitedByAnyone(SkyGraph.halfId(id, 0))) continue;
                    out.add(p != null ? p : RiftRegistry.edit(server, n -> n.ensureExtra(id, g.ref(), true)));
                }
        return out;
    }

    /**
     * Sets the far halves of the Well gates that lead to the well at {@code site}, on its rim, where they can be woken: only of gates whose near
     * half somebody has been to, so a well never shows a gate to a room nobody knows.
     */
    public static void setFarHalvesAtWell(ServerLevel end, io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site site) {
        for (RiftNetwork.Pair p : waiting(end, RiftExtras.Kind.WELL, site.x(), site.z()))
            setFarHalf(end, p, WELL_MARK, site.chunkX(), site.chunkZ());
    }

    /** As {@link #setFarHalvesAtWell}, for the Keeper's gates that lead to the {@code rift_gate_targets} structure {@code id} starting at {@code at}. */
    public static void setFarHalvesAtTarget(ServerLevel end, String id, net.minecraft.world.level.ChunkPos at) {
        for (RiftNetwork.Pair p : waiting(end, RiftExtras.Kind.TARGET, at.getMiddleBlockX(), at.getMiddleBlockZ()))
            setFarHalf(end, p, id, at.x, at.z);
    }

    /** What is set as somebody gets to where Keeper's or Well gate {@code x} leads, without going there (tests): the place's name and chunk, or null if it leads nowhere. */
    public static String setAsReached(ServerLevel end, RiftExtras.Extra x) {
        boolean well = x.kind() == RiftExtras.Kind.WELL;
        RiftRegistry.Target t = well ? lookUpWell(EndLattice.get(end.getServer()), x, end.getGameTime()) : lookUpTarget(end, x, end.getGameTime());
        if (!t.found()) return null;
        if (well) setFarHalvesAtWell(end, EndLattice.wells(end.getSeed()).siteInChunk(t.chunkX(), t.chunkZ()).orElseThrow());
        else setFarHalvesAtTarget(end, t.structure(), new net.minecraft.world.level.ChunkPos(t.chunkX(), t.chunkZ()));
        return t.structure() + " at chunk " + t.chunkX() + ", " + t.chunkZ();
    }

    private static void setFarHalf(ServerLevel end, RiftNetwork.Pair p, String structure, int cx, int cz) {
        MinecraftServer server = end.getServer();
        RiftExtras.Extra x = fromRef(EndLattice.get(server), p.extra());
        if (x == null) return;
        RiftRegistry.Target t = target(end, x);
        if (t.found() && t.structure().equals(structure) && t.chunkX() == cx && t.chunkZ() == cz) find(server, p, 1);
    }

    /** The hall or well Keeper's or Well gate {@code x} leads to: worked out once and saved, a miss looked for again only after {@code riftExtras.targetRetryTicks}. */
    private static RiftRegistry.Target target(ServerLevel end, RiftExtras.Extra x) {
        MinecraftServer server = end.getServer();
        RiftRegistry.Target t = RiftRegistry.target(server, x.ref());
        long now = end.getGameTime();
        if (t == null || !t.found() && now >= t.retryAt()) {
            t = x.kind() == RiftExtras.Kind.WELL ? lookUpWell(EndLattice.get(server), x, now) : lookUpTarget(end, x, now);
            RiftRegistry.noteTarget(server, x.ref(), t);
        }
        return t;
    }

    /** Where {@code t} lies, End x and z: a well's Heart, or the middle of a hall's first chunk. */
    private static int[] where(ClusterLattice l, RiftRegistry.Target t) {
        if (WELL_MARK.equals(t.structure())) {
            var site = EndLattice.wells(l.seed()).siteInChunk(t.chunkX(), t.chunkZ()).orElse(null);
            if (site != null) return new int[] {site.x(), site.z()};
        }
        return new int[] {t.chunkX() * 16 + 8, t.chunkZ() * 16 + 8};
    }

    /** End x and z of what gate {@code x} leads to, looked up if need be ({@code look}; else only if it is known); null if there is nothing or nobody has asked. */
    public static int[] leadsTo(ServerLevel end, RiftExtras.Extra x, boolean look) {
        if (!x.kind().setOnUse()) return x.half(1);
        RiftRegistry.Target t = look ? target(end, x) : RiftRegistry.target(end.getServer(), x.ref());
        return t == null || !t.found() ? null : where(EndLattice.get(end.getServer()), t);
    }

    private static BlockPos giveUp(MinecraftServer server, RiftExtras.Extra x, String why, long now) {
        EndOverhaul.LOGGER.warn("Extra Rift Gate {}: {}; trying again in {} ticks", x.ref(), why, EndOverhaulConfig.riftExtraTargetRetry());
        RiftRegistry.noteTarget(server, x.ref(), RiftRegistry.Target.miss(now + EndOverhaulConfig.riftExtraTargetRetry()));
        return null;
    }

    /**
     * Finds the nearest target structure to {@code x}'s planned far point within {@code riftExtras.targetSearch}: the
     * candidate chunks of each target's random-spread placement come from the seed alone, a Keeper's dungeon's are
     * thinned by {@link KeeperDungeonStructure#mayStart} (no chunk touched), and only the nearest
     * {@code riftExtras.targetChecks} left have their structure starts generated to confirm one.
     */
    private static RiftRegistry.Target lookUpTarget(ServerLevel end, RiftExtras.Extra x, long now) {
        RiftRegistry.Target miss = RiftRegistry.Target.miss(now + EndOverhaulConfig.riftExtraTargetRetry());
        var tag = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(KeeperDungeonStructure.TARGETS);
        if (tag.isEmpty()) return miss;
        int max = EndOverhaulConfig.riftExtraTargetSearch();
        ClusterLattice l = EndLattice.get(end.getServer());
        var state = end.getChunkSource().getGeneratorState();
        var sm = end.structureManager();
        record Cand(net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.Structure> s,
                net.minecraft.world.level.levelgen.structure.placement.StructurePlacement pl, net.minecraft.world.level.ChunkPos cp, double d) {}
        List<Cand> cands = new ArrayList<>();
        for (var holder : tag.get()) {
            for (var pl : state.getPlacementsForStructure(holder)) {
                if (pl instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread) {
                    int spacing = spread.spacing(), r = (int) Math.ceil(max / (spacing * 16.0)) + 1;
                    int ox = x.farX() >> 4, oz = x.farZ() >> 4;
                    java.util.Set<Long> seen = new HashSet<>();
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz++) {
                            var cp = spread.getPotentialStructureChunk(state.getLevelSeed(), ox + spacing * dx, oz + spacing * dz);
                            if (!seen.add(cp.toLong())) continue;
                            BlockPos at = spread.getLocatePos(cp);
                            double d = Math.hypot(at.getX() - x.farX(), at.getZ() - x.farZ());
                            if (d <= max) cands.add(new Cand(holder, pl, cp, d));
                        }
                } else {
                    // Not a random spread (a datapack's own target): the general search, within the same radius.
                    for (var h : io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, new BlockPos(x.farX(), 64, x.farZ()), 1, max)) {
                        var cp = new net.minecraft.world.level.ChunkPos(h.pos());
                        cands.add(new Cand(holder, pl, cp, h.distance()));
                    }
                }
            }
        }
        cands.sort(java.util.Comparator.comparingDouble(Cand::d));
        int checks = EndOverhaulConfig.riftExtraTargetChecks();
        for (Cand c : cands) {
            if (checks <= 0) break;
            if (c.s().is(KeeperDungeonStructure.KEY) && !KeeperDungeonStructure.mayStart(l, c.cp().x, c.cp().z)) continue;
            if (!c.pl().isStructureChunk(state, c.cp().x, c.cp().z)) continue;
            checks--;
            var r = sm.checkStructurePresence(c.cp(), c.s().value(), c.pl(), false);
            if (r == net.minecraft.world.level.levelgen.structure.StructureCheckResult.START_NOT_PRESENT) continue;
            if (r != net.minecraft.world.level.levelgen.structure.StructureCheckResult.START_PRESENT) {
                ChunkAccess chunk = end.getChunk(c.cp().x, c.cp().z, ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = sm.getStartForStructure(SectionPos.bottomOf(chunk), c.s().value(), chunk);
                if (start == null || !start.isValid()) continue;
            }
            EndOverhaul.LOGGER.info("Extra Rift Gate {} leads to {} at chunk {}, {} ({} blocks; {} of {} candidates confirmed)", x.ref(),
                    c.s().getRegisteredName(), c.cp().x, c.cp().z, (int) c.d(), EndOverhaulConfig.riftExtraTargetChecks() - checks, cands.size());
            return new RiftRegistry.Target(c.s().getRegisteredName(), c.cp().x, c.cp().z, 0);
        }
        EndOverhaul.LOGGER.warn("Extra Rift Gate {}: no rift_gate_targets structure within {} blocks of {}, {} ({} candidates, {} confirmed); trying again in {} ticks",
                x.ref(), max, x.farX(), x.farZ(), cands.size(), EndOverhaulConfig.riftExtraTargetChecks() - checks, EndOverhaulConfig.riftExtraTargetRetry());
        return miss;
    }

    // ---- the sky ----

    /** One half of an extra gate, joined to the other. A gate to a Keeper's hall or a well finds its far end on first use, wherever that is: its line may be any length. */
    private static SkyGraph.Placed star(String dimension, int x, int z, UUID pair, int side, @javax.annotation.Nullable RiftExtras.Extra extra) {
        return SkySync.gateStar(dimension, x, z, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, SkyGraph.halfId(pair, side), SkyGraph.halfId(pair, 1 - side),
                extra != null && extra.kind().setOnUse());
    }

    /**
     * Every registered extra gate as a star: each pair's halves where they stand (or, untouched, where generation put
     * them). A Keeper's or Well gate's far half shows once somebody has read the gate and it knows its hall or well. The planned ones nobody has touched are
     * {@link #planned}.
     */
    public static List<SkyGraph.Placed> stars(MinecraftServer server) {
        if (!EndOverhaulConfig.riftExtras()) return List.of();
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        RiftNetwork net = RiftRegistry.network(server);
        List<SkyGraph.Placed> out = new ArrayList<>();
        for (RiftNetwork.Pair p : net.pairs()) {
            if (p.extra() == null) continue;
            RiftExtras.Extra x = fromRef(l, p.extra());
            for (int side = 0; side < 2; side++) {
                RiftNetwork.Place at = p.half(side).placed();
                if (at != null) out.add(star(at.dimension(), at.x(), at.z(), p.id(), side, x));
                else if (!p.half(side).moved() && x != null) {
                    ServerLevel end = server.getLevel(Level.END);
                    int[] xz = side == 0 || end == null ? x.half(side) : leadsTo(end, x, false);
                    if (xz != null) out.add(star(DimensionScale.END, xz[0], xz[1], p.id(), side, x));
                }
            }
        }
        out.removeIf(java.util.Objects::isNull);
        return out;
    }

    /**
     * The extra gates planned among {@code near} (the clusters the sky shows, {@link SkySync#clustersInView}) that the
     * registry does not hold yet, each half where world generation puts it.
     */
    public static List<SkyGraph.Placed> planned(MinecraftServer server, List<Cluster> near) {
        if (!EndOverhaulConfig.riftExtras()) return List.of();
        ClusterLattice l = EndLattice.get(server);
        RiftNetwork net = RiftRegistry.network(server);
        Set<UUID> done = new HashSet<>();
        for (RiftNetwork.Pair p : net.pairs()) if (p.extra() != null) done.add(p.id());
        List<SkyGraph.Placed> out = new ArrayList<>();
        long seed = l.seed();
        for (Cluster c : near)
            for (Satellite s : c.satellites())
                for (RiftExtras.Extra x : plan(l, s)) {
                    UUID id = x.pair(seed);
                    if (done.contains(id)) continue;
                    for (int side = 0; side < 2; side++) {
                        if (side == 1 && x.kind().setOnUse()) continue;
                        int[] xz = x.half(side);
                        out.add(star(DimensionScale.END, xz[0], xz[1], id, side, x));
                    }
                }
        out.removeIf(java.util.Objects::isNull);
        return out;
    }
}
