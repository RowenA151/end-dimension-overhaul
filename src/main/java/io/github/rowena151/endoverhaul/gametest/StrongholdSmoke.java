package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.structure.StrongholdCampPiece;
import io.github.rowena151.endoverhaul.structure.StrongholdKind;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdStructure;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * The nearest Threshold Strongholds of every kind on their real land ({@code -Dendoverhaul.strongholdsPerKind=N}, one by
 * default): each is the kind the seed says, is held by whom it should be, and can be walked from its stair to its frame.
 */
public final class StrongholdSmoke {
    private StrongholdSmoke() {}

    /** The satellites nearest the world's middle whose stronghold is of each kind, at most {@code n} of each, from the seed alone. */
    public static Map<StrongholdKind, List<Satellite>> nearest(ClusterLattice l, int n) {
        List<Satellite> all = new ArrayList<>();
        for (Cluster c : l.clustersAround(0, 0, 5)) all.addAll(c.satellites());
        all.sort(Comparator.comparingDouble(s -> Math.hypot(s.x(), s.z())));
        Map<StrongholdKind, List<Satellite>> out = new EnumMap<>(StrongholdKind.class);
        for (Satellite s : all) {
            List<Satellite> of = out.computeIfAbsent(ThresholdStrongholdStructure.kind(l.seed(), s.x(), s.z()), k -> new ArrayList<>());
            if (of.size() < n) of.add(s);
        }
        return out;
    }

    static void check(ServerLevel ow, ClusterLattice l) {
        List<String> bad = new ArrayList<>();
        var structure = ow.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(ThresholdStrongholdStructure.KEY);
        var nearest = nearest(l, Integer.getInteger("endoverhaul.strongholdsPerKind", 1));
        for (StrongholdKind kind : StrongholdKind.values()) {
            if (!nearest.containsKey(kind)) bad.add("no " + kind + " within five clusters");
            for (Satellite s : nearest.getOrDefault(kind, List.of())) {
                long t = System.nanoTime();
                String what = kind + " at " + s.x() + ", " + s.z() + ": ";
                var start = ow.getChunk(s.x() >> 4, s.z() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure);
                if (start == null || !start.isValid()) {
                    bad.add(what + "no stronghold stands there");
                    continue;
                }
                ThresholdStrongholdPiece main = null;
                StrongholdCampPiece camp = null;
                for (var p : start.getPieces()) {
                    if (p instanceof ThresholdStrongholdPiece q) main = q;
                    if (p instanceof StrongholdCampPiece q) camp = q;
                    load(ow, p.getBoundingBox());
                }
                if (main == null || main.kind() != kind) {
                    bad.add(what + "it is " + (main == null ? "empty" : main.kind()));
                    continue;
                }
                BlockPos origin = new BlockPos(s.x() - ThresholdStrongholdPiece.FRAME_X, main.getBoundingBox().minY() + 4, s.z() - ThresholdStrongholdPiece.FRAME_Z);
                bad.addAll(StrongholdWalk.faults(ow, origin, main));
                var in = StrongholdWalk.inside(ow, origin);
                if (in.size() != main.garrison()) bad.add(what + in.size() + " illagers inside, not " + main.garrison());
                for (var m : in) if (StrongholdWalk.trouble(m) != null) bad.add(what + StrongholdWalk.trouble(m));
                int outside = 0;
                if ((camp == null) != (kind == StrongholdKind.SEALED)) bad.add(what + (camp == null ? "no camp" : "a camp"));
                if (camp != null) {
                    var at = ow.getEntitiesOfClass(Pillager.class, AABB.of(camp.getBoundingBox()).inflate(4, 10, 4));
                    at.removeAll(in);
                    outside = at.size();
                    if (outside != camp.camp().pillagers() && !camp.atSea()) bad.add(what + outside + " Pillagers at its camp, not " + camp.camp().pillagers() + " (" + camp.describe() + "): " + ow.getEntitiesOfClass(Pillager.class, AABB.of(camp.getBoundingBox()).inflate(60)));
                    for (var m : at) if (StrongholdWalk.trouble(m) != null) bad.add(what + "camp: " + StrongholdWalk.trouble(m));
                }
                EndOverhaul.LOGGER.info("SMOKE stronghold {}origin {}, {} inside, {} at its camp, rooms {} ({} ms)", what, origin.toShortString(), in.size(), outside, main.rooms(), (System.nanoTime() - t) / 1_000_000);
            }
        }
        if (!bad.isEmpty()) throw new IllegalStateException(String.join("; ", bad));
    }

    /** With a chunk more on every side: the creatures of the chunk loaded last can't be found yet. */
    private static void load(ServerLevel ow, BoundingBox b) {
        for (int cx = (b.minX() >> 4) - 1; cx <= (b.maxX() >> 4) + 1; cx++) for (int cz = (b.minZ() >> 4) - 1; cz <= (b.maxZ() >> 4) + 1; cz++) ow.getChunk(cx, cz, ChunkStatus.FULL, true);
    }
}
