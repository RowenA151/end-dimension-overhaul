package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The world-gen benchmark (perf pass, 2026-12-21): run with {@code ./gradlew runSmokeTest -PsmokeOnly=benchmark}.
 * Generates a fixed set of fresh chunks in up to thirteen areas (a domain, the Wastes, an Inverted Shelf patch, the deep layer,
 * a Ribbon region, lifted islands; and since Dec 22 four kinds of hollow, the Moult, the Bone Shoals and a free-standing arena) one status at a time on the server thread, logging ms a chunk per status, then
 * generates another fixed block of chunks per area all at once (the worker pool in parallel, as C2ME would) for
 * throughput. It logs a hash of every block and biome of the inner chunks after CARVERS (the noise, surface and
 * carvers: fully deterministic) and after FULL (features too), so an optimisation can prove it leaves the world
 * unchanged: compare the {@code BENCH hash} lines of two runs on the same seed. Logged only, never failed.
 */
final class WorldgenBenchmark {
    private WorldgenBenchmark() {}

    /** Inner chunks per area for the staged run: N x N, generated with a ring of one around them. */
    private static final int N = 6;
    /** Chunks per area for the parallel run: P x P at once. */
    private static final int P = 8;

    private static final ChunkStatus[] STAGES = {ChunkStatus.STRUCTURE_STARTS, ChunkStatus.BIOMES, ChunkStatus.NOISE,
            ChunkStatus.SURFACE, ChunkStatus.CARVERS, ChunkStatus.FEATURES, ChunkStatus.LIGHT, ChunkStatus.FULL};

    static void run(ServerLevel end, ClusterLattice l) {
        int e = l.settings().endScale();
        Cluster c0 = l.cluster(0, 0), c1 = l.cluster(1, 0);
        List<String> names = new ArrayList<>();
        List<int[]> spots = new ArrayList<>();
        names.add("domain");
        spots.add(new int[] {c0.centerX() * e + 2600, c0.centerZ() * e - 1500});
        names.add("wastes");
        spots.add(new int[] {(c0.centerX() + c1.centerX()) * e / 2 + 300, (c0.centerZ() + c1.centerZ()) * e / 2 - 300});
        int[] shelf = InvertedShelfSmoke.spot(l);
        if (shelf != null) {
            names.add("shelf");
            spots.add(new int[] {shelf[0] + 200, shelf[1] + 200});
        }
        int[] deep = deepSpot(l);
        if (deep != null) {
            names.add("deep");
            spots.add(deep);
        }
        int[] rib = VerticalTerrainSmoke.ribbonSpot(l);
        if (rib != null) {
            names.add("ribbons");
            spots.add(new int[] {rib[0] - 500, rib[1] + 300});
        }
        int[] lift = VerticalTerrainSmoke.liftedSpot(l);
        if (lift != null) {
            names.add("lifted");
            spots.add(new int[] {lift[0] - 300, lift[1] - 300});
        }
        // Dec 22: a chamber of each hollow kind, and a free-standing arena, each in the middle of its block of chunks (the
        // second nearest in the middle of the parallel block)
        List<int[]> second = new ArrayList<>();
        for (int i = 0; i < spots.size(); i++) second.add(null);
        for (String kind : List.of(UnderBiomes.HEART_HOLLOW, UnderBiomes.LANTERN_HOLLOW, UnderBiomes.CRYSTAL_HOLLOW, UnderBiomes.WEEPING_GROTTO)) {
            List<int[]> two = hollows(l, kind);
            if (two.size() < 2) continue;
            names.add(kind.substring(kind.indexOf(':') + 1));
            spots.add(new int[] {two.get(0)[0] - N * 8, two.get(0)[1] - N * 8});
            second.add(new int[] {two.get(1)[0] - P * 8, two.get(1)[1] - P * 8});
        }
        // the two biomes of the second Dec 22 round: the site nearest the spawn Eyrie, and the next one for the parallel block
        var moults = SkyMoult.around(l, SkyConfig.layout(), c0.centerX() * e, c0.centerZ() * e, 12);
        if (moults.size() > 1) {
            names.add("moult");
            spots.add(new int[] {moults.get(0).x() - N * 8, moults.get(0).z() - N * 8});
            second.add(new int[] {moults.get(1).x() - P * 8, moults.get(1).z() - P * 8});
        }
        List<int[]> falls = falls(l, c0.centerX() * e, c0.centerZ() * e);
        if (falls.size() > 1) {
            names.add("bone_shoals");
            spots.add(new int[] {falls.get(0)[0] - N * 8, falls.get(0)[1] - N * 8});
            second.add(new int[] {falls.get(1)[0] - P * 8, falls.get(1)[1] - P * 8});
        }
        List<int[]> arenas = arenas(l, c0.centerX() * e, c0.centerZ() * e);
        if (arenas.size() > 1) {
            names.add("arena");
            spots.add(new int[] {arenas.get(0)[0] - N * 8, arenas.get(0)[1] - N * 8});
            second.add(new int[] {arenas.get(1)[0] - P * 8, arenas.get(1)[1] - P * 8});
        }
        double[] totals = new double[STAGES.length];
        double parTotal = 0;
        for (int a = 0; a < spots.size(); a++) {
            int cx0 = spots.get(a)[0] >> 4, cz0 = spots.get(a)[1] >> 4;
            double[] ms = new double[STAGES.length];
            long preHash = 0;
            for (int s = 0; s < STAGES.length; s++) {
                ChunkStatus st = STAGES[s];
                // the ring of one round the inner block only up to CARVERS (a chunk's features need its neighbours there)
                int ring = s <= 4 ? 1 : 0, count = 0;
                long t0 = System.nanoTime();
                for (int i = -ring; i < N + ring; i++)
                    for (int j = -ring; j < N + ring; j++) {
                        end.getChunk(cx0 + i, cz0 + j, st, true);
                        count++;
                    }
                ms[s] = (System.nanoTime() - t0) / 1e6 / count;
                totals[s] += ms[s];
                if (st == ChunkStatus.CARVERS) preHash = hash(end, cx0, cz0);
            }
            long fullHash = hash(end, cx0, cz0);
            // parallel: a fresh P x P block well clear of the staged one, all requested at once
            int px = second.get(a) == null ? cx0 + 40 : second.get(a)[0] >> 4, pz = second.get(a) == null ? cz0 + 40 : second.get(a)[1] >> 4;
            double par = parallel(end, px, pz);
            parTotal += par;
            StringBuilder sb = new StringBuilder();
            for (int s = 0; s < STAGES.length; s++) sb.append(STAGES[s].getName()).append('=').append(String.format("%.2f", ms[s])).append(' ');
            EndOverhaul.LOGGER.info("BENCH area [{}] at {},{}: staged ms/chunk {}| sum {} | parallel {} ms/chunk ({} chunks/s)",
                    names.get(a), spots.get(a)[0], spots.get(a)[1], sb, String.format("%.2f", java.util.Arrays.stream(ms).sum()),
                    String.format("%.2f", par), String.format("%.1f", 1000 / par));
            EndOverhaul.LOGGER.info("BENCH hash [{}] carvers={} full={}", names.get(a), Long.toHexString(preHash), Long.toHexString(fullHash));
        }
        StringBuilder sb = new StringBuilder();
        double sum = 0;
        for (int s = 0; s < STAGES.length; s++) {
            sb.append(STAGES[s].getName()).append('=').append(String.format("%.2f", totals[s] / spots.size())).append(' ');
            sum += totals[s] / spots.size();
        }
        EndOverhaul.LOGGER.info("BENCH mean over {} areas: staged ms/chunk {}| sum {} | parallel {} ms/chunk", spots.size(), sb,
                String.format("%.2f", sum), String.format("%.2f", parTotal / spots.size()));
    }

    /** The two sites of a hollow kind nearest the spawn Eyrie (their middles). */
    private static List<int[]> hollows(ClusterLattice l, String id) {
        var sites = CaveBiomeDensity.sites(l);
        int k = -1;
        for (int i = 0; i < sites.kinds().size(); i++) if (sites.kinds().get(i).id().equals(id)) k = i;
        List<int[]> out = new ArrayList<>();
        if (k < 0) return out;
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < 60 && out.size() < 2; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    var s = sites.site(k, ox + dx, oz + dz);
                    if (s != null) out.add(new int[] {s.x(), s.z()});
                }
        return out;
    }

    /** The middles of the fallen dragons within 16 grid cells, nearest first. */
    private static List<int[]> falls(ClusterLattice l, double x, double z) {
        var falls = DragonfallSource.falls(l);
        int cell = falls.settings().cell(), ox = (int) Math.floor(x / cell), oz = (int) Math.floor(z / cell);
        List<int[]> out = new ArrayList<>();
        for (int dx = -16; dx <= 16; dx++)
            for (int dz = -16; dz <= 16; dz++) {
                var s = falls.site(ox + dx, oz + dz);
                if (s != null) out.add(new int[] {(int) s.x(), (int) s.z()});
            }
        out.sort(java.util.Comparator.comparingDouble(s -> (s[0] - x) * (s[0] - x) + (s[1] - z) * (s[1] - z)));
        return out;
    }

    /** The free-standing arenas nearest the spawn Eyrie, and how long planning a fresh square of them takes (logged). */
    private static List<int[]> arenas(ClusterLattice l, double x, double z) {
        List<int[]> out = new ArrayList<>();
        for (var s : WildDungeonSites.near(l, x, z, 6000)) out.add(new int[] {s.x(), s.z()});
        double worst = 0, all = 0;
        int n = 40;
        for (int i = 0; i < n; i++) {
            long t0 = System.nanoTime();
            WildDungeonSites.site(l, 500 + i, -300);
            double ms = (System.nanoTime() - t0) / 1e6;
            worst = Math.max(worst, ms);
            all += ms;
        }
        EndOverhaul.LOGGER.info("BENCH arenas at {}: planning a square {} ms, worst {} ms ({} squares)", out.stream().limit(2).map(java.util.Arrays::toString).toList(),
                String.format("%.2f", all / n), String.format("%.2f", worst), n);
        return out;
    }

    /** A deep slab near the spawn Eyrie, or null. */
    private static int[] deepSpot(ClusterLattice l) {
        DeepLayer layer = DeepLayerDensity.layer(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = layer.settings().cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell) + 6, oz = Math.floorDiv(c0.centerZ() * e, cell) + 6;
        for (int r = 0; r < 30; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    DeepLayer.Slab sl = layer.slab(ox + dx, oz + dz);
                    if (sl != null && !sl.spout()) return new int[] {(int) sl.x() - 40, (int) sl.z() - 40};
                }
        return null;
    }

    /** Wall-clock ms a chunk for P x P fresh chunks requested to FULL all at once. */
    private static double parallel(ServerLevel end, int cx0, int cz0) {
        ServerChunkCache cs = end.getChunkSource();
        List<CompletableFuture<ChunkResult<ChunkAccess>>> fs = new ArrayList<>();
        long t0 = System.nanoTime();
        for (int i = 0; i < P; i++)
            for (int j = 0; j < P; j++) fs.add(cs.getChunkFuture(cx0 + i, cz0 + j, ChunkStatus.FULL, true));
        CompletableFuture<Void> all = CompletableFuture.allOf(fs.toArray(new CompletableFuture[0]));
        while (!all.isDone()) if (!cs.pollTask()) java.util.concurrent.locks.LockSupport.parkNanos(200_000);
        return (System.nanoTime() - t0) / 1e6 / (P * P);
    }

    /** FNV-style hash of every block state and biome of the inner N x N chunks. */
    private static long hash(ServerLevel end, int cx0, int cz0) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < N; i++)
            for (int j = 0; j < N; j++) {
                ChunkAccess ch = end.getChunk(cx0 + i, cz0 + j, ChunkStatus.EMPTY, true);
                for (LevelChunkSection sec : ch.getSections()) {
                    for (int y = 0; y < 16; y++)
                        for (int z = 0; z < 16; z++)
                            for (int x = 0; x < 16; x++) h = (h ^ Block.getId(sec.getBlockState(x, y, z))) * 0x100000001b3L;
                    for (int y = 0; y < 4; y++)
                        for (int z = 0; z < 4; z++)
                            for (int x = 0; x < 4; x++) {
                                Holder<Biome> b = sec.getNoiseBiome(x, y, z);
                                h = (h ^ b.unwrapKey().map(k -> k.location().toString().hashCode()).orElse(0)) * 0x100000001b3L;
                            }
                }
            }
        return h;
    }
}
