package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.command.Locate.Found;
import io.github.rowena151.endoverhaul.command.Locate.Reach;
import io.github.rowena151.endoverhaul.command.LocateStructures.Dim;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * {@code /endoverhaul locate biome}: samples the dimension's biome source on a worker thread (biome sources are thread
 * safe: world gen runs them in parallel), so even a far search costs the server tick nothing. It walks square rings of
 * columns outward, nearest first, sampling each column at several heights (cave biomes, the deep layer), and stops once
 * every wanted biome is found and nothing nearer can turn up.
 */
public final class LocateBiomes {
    private LocateBiomes() {}

    private static java.util.concurrent.ForkJoinPool pool;

    private static synchronized java.util.concurrent.ForkJoinPool pool() {
        if (pool == null) {
            java.util.concurrent.atomic.AtomicInteger n = new java.util.concurrent.atomic.AtomicInteger();
            pool = new java.util.concurrent.ForkJoinPool(LocateConfig.biomeThreads(), p -> {
                var t = java.util.concurrent.ForkJoinPool.defaultForkJoinWorkerThreadFactory.newThread(p);
                t.setName("endoverhaul-locate-biome-" + n.incrementAndGet());
                t.setDaemon(true);
                return t;
            }, null, false);
        }
        return pool;
    }

    /** One found biome: where (x, sampled y, z) and its horizontal distance. */
    public record BiomeHit(Holder<Biome> biome, BlockPos pos, double distance) {}

    static int run(CommandContext<CommandSourceStack> c, Dim d, @Nullable ResourceOrTagKeyArgument.Result<Biome> target, Reach reach)
            throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerLevel level = Locate.level(src, d);
        BlockPos origin = Locate.originIn(src, d);
        List<Holder<Biome>> wanted = new ArrayList<>(Locate.biomesIn(level));
        if (target != null) {
            wanted.removeIf(h -> !target.test(h));
            if (wanted.isEmpty()) throw Locate.NOT_HERE.create(target.asPrintable());
        }
        wanted.sort(Comparator.comparing(h -> h.unwrapKey().map(k -> k.location().toString()).orElse("")));
        int step = reach.word().equals("far") || reach.blocks() > LocateConfig.biomeNear() ? LocateConfig.biomeStepFar() : LocateConfig.biomeStepNear();
        Scan scan = new Scan(level, wanted, origin, reach.blocks(), step, LocateConfig.biomeStepY());
        String what = (target == null ? "every biome" : Locate.pretty(target.asPrintable())) + " in " + d.label;
        String again = "/endoverhaul locate biome " + d.id + (target == null ? "" : " " + target.asPrintable());
        LocateJobs.start(new LocateJobs.Job(src, what) {
            // Its own pool: the ring's parallel sampling forks into the pool it runs on, and world gen's workers stay free.
            final CompletableFuture<Void> work = CompletableFuture.runAsync(scan, pool());

            @Override
            protected boolean step(long deadline) {
                return work.isDone();
            }

            @Override
            protected double progress() {
                return scan.progress();
            }

            @Override
            protected void stop() {
                super.stop();
                scan.cancelled = true;
            }

            @Override
            protected void report(boolean partial) {
                List<BiomeHit> hits = scan.hits();
                List<Found> found = new ArrayList<>();
                for (BiomeHit h : hits) {
                    ResourceLocation id = h.biome().unwrapKey().orElseThrow().location();
                    found.add(new Found(Locate.pretty(id), id + "\nClick to search for it alone", "/endoverhaul locate biome " + d.id + " " + id, h.pos(), true,
                            h.distance(), "/endoverhaul locate goto " + d.id + " pos " + h.pos().getX() + " " + h.pos().getY() + " " + h.pos().getZ()));
                }
                String title = target == null ? "Nearest biomes in " + d.label : "Nearest " + Locate.pretty(target.asPrintable()) + " in " + d.label;
                Locate.send(source, title, Locate.from(source, d, origin), reach, partial || work.isCompletedExceptionally(), origin, found, again, found.size());
                if (target == null || wanted.size() > 1) {
                    List<ResourceLocation> missing = wanted.stream().filter(w -> hits.stream().noneMatch(h -> h.biome().equals(w)))
                            .map(w -> w.unwrapKey().orElseThrow().location()).toList();
                    if (!missing.isEmpty() && !found.isEmpty())
                        Locate.sendMissing(source, reach, missing, id -> "/endoverhaul locate biome " + d.id + " " + id);
                }
            }
        });
        return 1;
    }

    /** The search itself: no level access, only the biome source and its sampler. */
    public static final class Scan implements Runnable {
        private final BiomeSource biomes;
        private final Climate.Sampler sampler;
        private final List<Holder<Biome>> wanted;
        private final int ox, oz, maxBlocks, step;
        private final int[] ys;
        private final Map<Holder<Biome>, BiomeHit> best = new HashMap<>();
        volatile boolean cancelled;
        private volatile double progress;

        public Scan(ServerLevel level, List<Holder<Biome>> wanted, BlockPos origin, int maxBlocks, int step, int stepY) {
            this.biomes = level.getChunkSource().getGenerator().getBiomeSource();
            this.sampler = level.getChunkSource().randomState().sampler();
            this.wanted = List.copyOf(wanted);
            this.ox = origin.getX();
            this.oz = origin.getZ();
            this.maxBlocks = maxBlocks;
            this.step = Math.max(4, step);
            // Heights from the searcher's own outward, so a surface biome is reported at the surface's height band.
            int min = level.getMinBuildHeight(), max = level.getMaxBuildHeight() - 1, oy = Math.max(min, Math.min(max, origin.getY()));
            List<Integer> h = new ArrayList<>();
            for (int y = min + stepY / 2; y <= max; y += Math.max(4, stepY)) h.add(y);
            h.sort(Comparator.comparingInt(y -> Math.abs(y - oy)));
            this.ys = h.stream().mapToInt(Integer::intValue).toArray();
        }

        double progress() {
            return progress;
        }

        /** Every wanted biome found, nearest first (read once {@link #run} has finished or been cancelled). */
        public synchronized List<BiomeHit> hits() {
            List<BiomeHit> out = new ArrayList<>(best.values());
            out.sort(Comparator.comparingDouble(BiomeHit::distance));
            return out;
        }

        @Override
        public void run() {
            int rings = (int) Math.ceil(maxBlocks / (double) step);
            var want = new java.util.HashSet<>(wanted);
            for (int r = 0; r <= rings && !cancelled; r++) {
                progress = r / (double) Math.max(1, rings);
                double ringMin = r * (double) step; // nearest any column of this ring can be
                if (done(ringMin)) break;
                int ring = r;
                int sides = Math.max(1, 8 * r);
                // Each ring's columns are sampled in parallel; what they find is merged in order.
                List<BiomeHit> found = IntStream.range(0, sides).parallel().mapToObj(i -> column(ring, i, want))
                        .flatMap(List::stream).toList();
                synchronized (this) {
                    for (BiomeHit h : found) {
                        BiomeHit b = best.get(h.biome());
                        if (b == null || h.distance() < b.distance()) best.put(h.biome(), h);
                    }
                }
            }
            progress = 1;
        }

        /** Done when every wanted biome is found and each nearer than any column still to come. */
        private synchronized boolean done(double ringMin) {
            if (best.size() < wanted.size()) return false;
            for (BiomeHit h : best.values()) if (h.distance() > ringMin) return false;
            return true;
        }

        /** Column {@code i} of ring {@code r} (walking the square's edge), sampled at every height. */
        private List<BiomeHit> column(int r, int i, java.util.Set<Holder<Biome>> want) {
            int dx, dz;
            if (r == 0) {
                dx = 0;
                dz = 0;
            } else {
                int side = i / (2 * r), off = i % (2 * r);
                switch (side) {
                    case 0 -> { dx = -r + off; dz = -r; }
                    case 1 -> { dx = r; dz = -r + off; }
                    case 2 -> { dx = r - off; dz = r; }
                    default -> { dx = -r; dz = r - off; }
                }
            }
            int x = ox + dx * step, z = oz + dz * step;
            double dist = Math.sqrt((double) (x - ox) * (x - ox) + (double) (z - oz) * (z - oz));
            if (dist > maxBlocks) return List.of();
            List<BiomeHit> out = null;
            for (int y : ys) {
                Holder<Biome> b = biomes.getNoiseBiome(x >> 2, y >> 2, z >> 2, sampler);
                if (!want.contains(b)) continue;
                if (out == null) out = new ArrayList<>(2);
                else if (out.stream().anyMatch(h -> h.biome().equals(b))) continue;
                out.add(new BiomeHit(b, new BlockPos(x, y, z), dist));
            }
            return out == null ? List.of() : out;
        }
    }
}
