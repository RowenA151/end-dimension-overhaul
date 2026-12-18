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
 * half again, the far half of a target gate set at its structure the first time it is wanted, and the gates' stars.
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
            if (ClusterIslandsDensity.height(l, x, z) < solid) return false;
            for (int[] d : new int[][] {{8, 0}, {-8, 0}, {0, 8}, {0, -8}}) if (ClusterIslandsDensity.height(l, x + d[0], z + d[1]) <= 0) return false;
            return true;
        };
    }

    /** Off the Lattice Gates' sites (by {@code riftExtras.gateClearance}) and the First's wells (by {@code riftExtras.wellClearance}). */
    public static RiftExtras.Clear clear(ClusterLattice l) {
        int r = EndOverhaulConfig.riftExtraGateClearance(), w = EndOverhaulConfig.riftExtraWellClearance();
        return (x, z) -> EndLattice.gates(l.seed()).near(x, z, r).isEmpty()
                && (w <= 0 || io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l).near(x, z, w).isEmpty());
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
                    if (x.kind() != RiftExtras.Kind.TARGET && x.farX() >> 4 == cx && x.farZ() >> 4 == cz) out.add(x);
        return out;
    }

    /**
     * Sets a half of {@code x} at {@code p} during world generation: lit (no chains), its block entity carrying the
     * pair, side and the gate's ref, so the registry learns of it the first time it is touched.
     */
    public static void setHalf(LevelAccessor level, BlockPos p, RiftExtras.Extra x, long seed, int side) {
        level.setBlock(p, ModRift.RIFT_GATE.get().defaultBlockState().setValue(RiftGateBlock.CHAINED, false), 2);
        if (level.getBlockEntity(p) instanceof RiftGateBlockEntity be) {
            be.set(x.pair(seed), side, null);
            be.setExtra(x.ref());
        }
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
     * target gate's far half that has not been set yet (setting it is a player's job, not a wandering mob's).
     */
    public static boolean farTargetUnset(MinecraftServer server, RiftNetwork.Pair pair, int side) {
        if (side != 1 || pair.extra() == null || pair.half(1).placed() != null) return false;
        RiftExtras.Extra x = fromRef(EndLattice.get(server), pair.extra());
        return x != null && x.kind() == RiftExtras.Kind.TARGET;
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
            spots.add(new BlockPos(cx, end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz) + 1, cz));
        }
        for (BlockPos p : spots) {
            end.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.FULL, true);
            if (end.getBlockEntity(p) instanceof RiftGateBlockEntity be && pair.equals(be.pair())) return p;
        }
        for (BlockPos p : spots) {
            if (!end.getBlockState(p).isAir() || end.getBlockState(p.below()).isAir()) continue;
            end.setBlock(p, ModRift.RIFT_GATE.get().defaultBlockState().setValue(RiftGateBlock.CHAINED, false), Block.UPDATE_ALL);
            if (end.getBlockEntity(p) instanceof RiftGateBlockEntity be) {
                be.set(pair, 1, null);
                be.setExtra(x.ref());
            }
            EndOverhaul.LOGGER.debug("Extra Rift Gate {} set its far half at {} {}", x.ref(), t.structure(), p);
            return p;
        }
        return giveUp(server, x, "no room for its far half (arrival " + arrive + ")", now);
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

    /**
     * Every registered extra gate as a star: each pair's halves where they stand (or, untouched, where generation put
     * them). A target gate's far half shows once it has been set. The planned ones nobody has touched are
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
                if (at != null) out.add(SkySync.gateStar(at.dimension(), at.x(), at.z(), SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, SkyGraph.halfId(p.id(), side)));
                else if (!p.half(side).moved() && x != null && !(side == 1 && x.kind() == RiftExtras.Kind.TARGET)) {
                    int[] xz = x.half(side);
                    out.add(SkySync.gateStar(DimensionScale.END, xz[0], xz[1], SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, SkyGraph.halfId(p.id(), side)));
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
                        if (side == 1 && x.kind() == RiftExtras.Kind.TARGET) continue;
                        int[] xz = x.half(side);
                        out.add(SkySync.gateStar(DimensionScale.END, xz[0], xz[1], SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, SkyGraph.halfId(id, side)));
                    }
                }
        out.removeIf(java.util.Objects::isNull);
        return out;
    }
}
