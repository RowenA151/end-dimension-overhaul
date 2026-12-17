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
import net.minecraft.server.level.ServerPlayer;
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

    /** Island height (vanilla units) the far half's middle needs: a little more than a sliver of rock. */
    private static final float SOLID = 12f;
    private static final int CACHE_MAX = 16384;

    private record Key(long seed, long cell, int index) {}

    private static final ConcurrentHashMap<Key, List<RiftExtras.Extra>> PLANS = new ConcurrentHashMap<>();

    public static void register() {
        SkySync.addSource(RiftExtraGates::stars);
    }

    /** Ground at End (x, z) and round it, as the island density has it (no level access). */
    public static RiftExtras.Land land(ClusterLattice l) {
        return (x, z) -> {
            if (ClusterIslandsDensity.height(l, x, z) < SOLID) return false;
            for (int[] d : new int[][] {{8, 0}, {-8, 0}, {0, 8}, {0, -8}}) if (ClusterIslandsDensity.height(l, x + d[0], z + d[1]) <= 0) return false;
            return true;
        };
    }

    /** Off the Lattice Gates' sites. */
    public static RiftExtras.Clear clear(ClusterLattice l) {
        return (x, z) -> EndLattice.gates(l.seed()).near(x, z, 128).isEmpty();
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
     * Sets the far half of target gate {@code x} at the nearest {@code #endoverhaul:rift_gate_targets} structure to its
     * planned far point: beside where the Keeper's dungeon receives travellers (its corridor), or on the ground at the
     * middle of any other target. Null when no target lies within {@code riftExtras.targetSearch}.
     */
    static BlockPos placeAtTarget(ServerLevel end, RiftExtras.Extra x, UUID pair) {
        var reg = end.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var tag = reg.getTag(KeeperDungeonStructure.TARGETS);
        if (tag.isEmpty()) return null;
        BlockPos origin = new BlockPos(x.farX(), 64, x.farZ());
        io.github.rowena151.endoverhaul.command.LocateStructures.Hit best = null;
        for (var holder : tag.get()) {
            for (var h : io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, origin, 1, EndOverhaulConfig.riftExtraTargetSearch()))
                if (best == null || h.distance() < best.distance()) best = h;
        }
        if (best == null) {
            EndOverhaul.LOGGER.warn("Extra Rift Gate {}: no rift_gate_targets structure within {} blocks of {}", x.ref(), EndOverhaulConfig.riftExtraTargetSearch(), origin);
            return null;
        }
        ChunkAccess chunk = end.getChunk(best.pos().getX() >> 4, best.pos().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), best.structure().value(), chunk);
        if (start == null || !start.isValid()) return null;
        BlockPos arrive = KeeperDungeonStructure.arrival(start).orElse(null);
        List<BlockPos> spots = new ArrayList<>();
        if (arrive != null) {
            for (Direction d : new Direction[] {Direction.WEST, Direction.EAST}) {
                spots.add(arrive.relative(d));
                spots.add(arrive.relative(d).south());
                spots.add(arrive.relative(d).south(2));
            }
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
            EndOverhaul.LOGGER.debug("Extra Rift Gate {} set its far half at {} {}", x.ref(), best.structure().getRegisteredName(), p);
            return p;
        }
        EndOverhaul.LOGGER.warn("Extra Rift Gate {}: no room for its far half at {} (arrival {})", x.ref(), best.pos(), arrive);
        return null;
    }

    // ---- the sky ----

    /**
     * Every extra gate as a star: each registered pair's halves where they stand (or, untouched, where generation put
     * them), and the planned halves of the clusters round every player and the spawn cluster. A target gate's far half
     * shows once it has been set.
     */
    public static List<SkyGraph.Placed> stars(MinecraftServer server) {
        if (!EndOverhaulConfig.riftExtras()) return List.of();
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        RiftNetwork net = RiftRegistry.network(server);
        List<SkyGraph.Placed> out = new ArrayList<>();
        Set<UUID> done = new HashSet<>();
        for (RiftNetwork.Pair p : net.pairs()) {
            if (p.extra() == null) continue;
            done.add(p.id());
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
        Set<Long> clusters = new HashSet<>();
        List<Cluster> near = new ArrayList<>();
        List<double[]> around = new ArrayList<>();
        around.add(new double[] {l.cluster(0, 0).centerX(), l.cluster(0, 0).centerZ()});
        for (ServerPlayer pl : server.getPlayerList().getPlayers()) {
            if (pl.level().dimension() == Level.END) around.add(new double[] {pl.getX() / e, pl.getZ() / e});
            else if (pl.level().dimension() == Level.OVERWORLD) around.add(new double[] {pl.getX(), pl.getZ()});
        }
        for (double[] a : around)
            for (Cluster c : l.clustersAround(a[0], a[1], 1)) if (clusters.add(c.cell().key())) near.add(c);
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
