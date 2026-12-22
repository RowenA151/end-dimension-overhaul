package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.IslandRock;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The smoke test's look at the cave biomes near the spawn Eyrie, as generated: the island hosts most of each chamber
 * (columns it can't hold stay solid, {@link CaveBiomeDensity}), and the way in is open from the island top to the room.
 */
final class CaveSitesSmoke {
    private CaveSitesSmoke() {}

    /** Sites of each kind looked at ({@code -Dendoverhaul.caveSites} for a wider look). */
    private static final int EACH = Integer.getInteger("endoverhaul.caveSites", 2);
    /** The least share of a chamber's planned columns that must be open (a Weeping Grotto fills much of its own with its stair). */
    private static final double WHOLE = 0.75, STAIR = 0.3;
    /** The air that counts a grotto's column as open: its stair climbs from floor to roof, so half the height is too much to ask over it. */
    private static final int HEADROOM = 3;
    /** The share of a room's middle that must stand on something, over the void and over natural caves alike. */
    private static final double FOOTED = 0.98;
    /** How far over the chamber the way in is followed (past the island's top in most places), and the thickest thing in it that isn't a stop: a ledge or a root. */
    private static final int WAY_IN = 16, LEDGE = 2;

    static void check(ServerLevel end, ClusterLattice l) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        double ox = c0.centerX() * (double) e, oz = c0.centerZ() * (double) e;
        List<String> bad = new ArrayList<>();
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Kind kind = sites.kinds().get(k);
            List<CaveSites.Site> found = new ArrayList<>();
            int cx = Math.floorDiv((int) ox, kind.cell()), cz = Math.floorDiv((int) oz, kind.cell());
            for (int r = 0; r < 40 && found.size() < EACH; r++)
                for (int i = -r; i <= r; i++)
                    for (int j = -r; j <= r; j++) {
                        CaveSites.Site s = Math.max(Math.abs(i), Math.abs(j)) == r ? sites.site(k, cx + i, cz + j) : null;
                        if (s != null) found.add(s);
                    }
            found.sort(Comparator.comparingDouble(s -> Math.hypot(s.x() - ox, s.z() - oz)));
            if (found.isEmpty()) bad.add("no " + kind.id() + " within 40 cells of the spawn Eyrie");
            planned(end, l, sites, k, ox, oz, bad);
            for (CaveSites.Site s : found.subList(0, Math.min(EACH, found.size()))) {
                String line = look(end, s, bad);
                EndOverhaul.LOGGER.info("SMOKE cave {} at {} {}, {} from the Eyrie: {}", kind.id(), s.x(), s.z(), (int) Math.hypot(s.x() - ox, s.z() - oz), line);
            }
        }
        if (!bad.isEmpty()) throw new IllegalStateException(String.join("; ", bad));
    }

    /** Sites of each kind measured by the noise alone, and the share of a room's middle that must have rock under its floor and over its roof. */
    private static final int MEASURED = 60;
    private static final double SOUND = 0.75, MOST = 0.9;

    /**
     * The nearest {@link #MEASURED} rooms of a kind against the island's own noise, without generating them: a floor
     * planned under the island's underside hangs over the void, a roof planned over its top leaves the room uncut
     * (Dec 22, seeds 77 and 123456789: a Choir Tree under its island, half a Heart Hollow solid).
     * Where a column still misses, the roof sinks with the ground over it and slate foots the floor ({@code CaveWalls.footing}).
     */
    private static void planned(ServerLevel end, ClusterLattice l, CaveSites sites, int k, double ox, double oz, List<String> bad) {
        CaveSites.Kind kind = sites.kinds().get(k);
        if (kind.breach() != null) return; // its keel brings its own rock
        DensityFunction[] island = {null};
        end.getChunkSource().randomState().router().finalDensity().mapAll(new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction f) {
                if (f instanceof CaveBiomeDensity c) island[0] = c.island();
                return f;
            }
        });
        // /locate biome and everything else that asks for the nearest biome finds the nearest room, whatever height it asks from
        CaveSites.Site next = sites.nearest(k, (int) ox, (int) oz, 6400);
        if (next == null) bad.add("no " + kind.id() + " to locate within 6400 blocks of the spawn Eyrie");
        else {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(kind.id()));
            var found = end.findClosestBiome3d(b -> b.is(key), new BlockPos((int) ox, 70, (int) oz), 6400, 32, 64);
            if (found == null || found.getFirst().getX() != next.x() || found.getFirst().getZ() != next.z()) bad.add("locating " + kind.id() + " gives " + found + ", not the room at " + next.x() + " " + next.z());
            else if (!end.getBiome(found.getFirst()).is(key)) bad.add("the " + kind.id() + " located at " + found.getFirst() + " has another biome");
        }
        IslandRock plan = new IslandRock(l);
        for (int i = 0; i < 64; i++) { // the plans read the same rock the world is made of
            int x = (int) ox + i * 88, y = 8 + i % 12 * 4, z = (int) oz - i * 56;
            double real = island[0].compute(new DensityFunction.SinglePointContext(x, y, z)), planned = plan.density(x, y, z);
            if (Math.abs(real - planned) > 1e-3) throw new IllegalStateException("IslandRock reads " + planned + " at " + x + " " + y + " " + z + ", the world has " + real);
        }
        int cx = Math.floorDiv((int) ox, kind.cell()), cz = Math.floorDiv((int) oz, kind.cell()), seen = 0, sound = 0, floors = 0, roofs = 0, columns = 0;
        CaveSites.Site worst = null;
        double least = 1;
        for (int r = 0; r < 40 && seen < MEASURED; r++)
            for (int i = -r; i <= r && seen < MEASURED; i++)
                for (int j = -r; j <= r && seen < MEASURED; j++) {
                    CaveSites.Site s = Math.max(Math.abs(i), Math.abs(j)) == r ? sites.site(k, cx + i, cz + j) : null;
                    if (s == null) continue;
                    seen++;
                    int n = 0, good = 0;
                    for (int x = s.x() - 24; x <= s.x() + 24; x += 3)
                        for (int z = s.z() - 24; z <= s.z() + 24; z += 3) {
                            if (CaveSites.out(s, x, z) > 0.75) continue;
                            boolean floor = rock(island[0], x, s.floor() - UnderConfig.caveFloorThickness(), z);
                            boolean roof = rock(island[0], x, (int) Math.ceil(CaveSites.roofAt(s, x, z)) + UnderConfig.caveRoofThickness(), z);
                            n++;
                            if (floor && roof) good++;
                            if (!floor) floors++;
                            if (!roof) roofs++;
                        }
                    columns += n;
                    double share = good / (double) Math.max(1, n);
                    if (share >= SOUND) sound++;
                    if (share < least) {
                        least = share;
                        worst = s;
                    }
                }
        EndOverhaul.LOGGER.info("SMOKE cave {} planned: {} of {} rooms fit their island ({} of {} columns have no rock under the floor, {} none over the roof); worst {}", kind.id(),
                sound, seen, floors, columns, roofs, worst == null ? "none" : (int) (least * 100) + "% at " + worst.x() + " " + worst.floor() + " " + worst.z() + " h " + worst.h());
        if (sound < seen * MOST) bad.add("only " + sound + " of " + seen + " planned " + kind.id() + " rooms fit their island");
    }

    private static boolean rock(DensityFunction island, int x, int y, int z) {
        return island.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0;
    }

    /**
     * What is wrong with the landmark over a site's way in, or null: its tallest piece must rise most of the least height
     * over the planned ground and hang together, block to block, down to the ground (Dec 22, review of PR 546: the root arch's
     * two halves mostly didn't meet). An arch must come down on both sides.
     */
    private static String landmark(ServerLevel end, CaveSites.Site s) {
        if (UnderConfig.landmarkHeightMax() <= 0) return null;
        List<net.minecraft.world.level.block.Block> made = switch (s.kind().form()) {
            case SHARDS -> List.of(Blocks.AMETHYST_BLOCK, Blocks.CALCITE);
            case LOBES -> List.of(ModChorusWood.CHORUS_WOOD.get());
            case BOWL -> List.of(ModUnder.HEARTVEIN.get());
            case PLAIN -> List.of(ModGround.VOID_SLATE.get(), ModUnder.WEEPING_STONE.get());
        };
        double[] a = CaveSites.axis(s, s.kind().breach() != null ? s.kind().breach().mouthFromY() + 10 : s.top() + 20);
        ClusterLattice l = EndLattice.activeOrNull();
        int reach = (int) Math.ceil(s.kind().mouthR() * 1.3 + 9), ax = (int) Math.floor(a[0]), az = (int) Math.floor(a[1]);
        BlockPos top = null;
        double rise = 0;
        for (int x = ax - reach; x <= ax + reach; x++)
            for (int z = az - reach; z <= az + reach; z++) {
                double ground = CaveBiomeDensity.ground(l, x, z);
                if (Double.isNaN(ground)) continue;
                for (int y = (int) ground + 40; y > ground + rise; y--)
                    if (made.contains(end.getBlockState(new BlockPos(x, y, z)).getBlock())) {
                        top = new BlockPos(x, y, z);
                        rise = y - ground;
                    }
            }
        if (rise < UnderConfig.landmarkHeightMin() * 0.6) return "its landmark rises only " + (int) rise + " blocks";
        java.util.Set<BlockPos> whole = new java.util.HashSet<>(List.of(top));
        java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>(whole);
        List<BlockPos> feet = new ArrayList<>();
        while (!next.isEmpty() && whole.size() < 20000) {
            BlockPos p = next.poll();
            net.minecraft.world.level.block.state.BlockState under = end.getBlockState(p.below());
            if (!made.contains(under.getBlock()) && under.isSolidRender(end, p.below())) feet.add(p);
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1)))
                if (Math.abs(q.getX() - ax) <= reach + 8 && Math.abs(q.getZ() - az) <= reach + 8 && !whole.contains(q) && made.contains(end.getBlockState(q).getBlock())) {
                    whole.add(q.immutable());
                    next.add(q.immutable());
                }
        }
        if (feet.isEmpty()) return "its landmark's top at " + top + " doesn't stand on anything";
        if (s.kind().form() == CaveSites.Form.LOBES) {
            double wide = 0;
            for (BlockPos p : feet) for (BlockPos q : feet) wide = Math.max(wide, Math.hypot(p.getX() - q.getX(), p.getZ() - q.getZ()));
            if (wide < s.kind().mouthR() * 2) return "its root arch comes down on one side only (feet " + (int) wide + " apart)";
        }
        return null;
    }

    private static String look(ServerLevel end, CaveSites.Site s, List<String> bad) {
        int reach = 32;
        for (int cx = (s.x() - reach) >> 4; cx <= (s.x() + reach) >> 4; cx++)
            for (int cz = (s.z() - reach) >> 4; cz <= (s.z() + reach) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int planned = 0, open = 0, middle = 0, footed = 0;
        if (s.kind().breach() == null)
            for (int x = s.x() - reach; x <= s.x() + reach; x++)
                for (int z = s.z() - reach; z <= s.z() + reach; z++) {
                    double roof = CaveSites.roofAt(s, x, z);
                    if (roof < s.floor() + 5) continue;
                    planned++;
                    int air = 0;
                    for (int y = s.floor(); y <= roof; y++) if (!end.getBlockState(m.set(x, y, z)).isSolidRender(end, m)) air++;
                    // at least half the planned height: neither left solid nor sunk to a crawl
                    if (s.kind().form() == CaveSites.Form.PLAIN ? air >= HEADROOM : air * 2 >= roof - s.floor()) open++;
                    if (CaveSites.out(s, x, z) > 0.6) continue;
                    middle++;
                    if (!end.getBlockState(m.set(x, s.floor() - 1, z)).isAir()) footed++;
                }
        String mark = landmark(end, s);
        if (mark != null) bad.add(s.kind().id() + " at " + s.x() + " " + s.floor() + " " + s.z() + ": " + mark);
        double share = planned == 0 ? 1 : open / (double) planned;
        int run = 0, stop = 0;
        StringBuilder in = new StringBuilder();
        for (int y = s.top(); y <= s.top() + WAY_IN; y++) {
            double[] a = CaveSites.axis(s, y);
            m.set((int) Math.floor(a[0]), y, (int) Math.floor(a[1]));
            run = end.getBlockState(m).isSolidRender(end, m) ? run + 1 : 0;
            stop = Math.max(stop, run);
            if (run > 0) in.append(' ').append(y).append('=').append(end.getBlockState(m).getBlock().getDescriptionId());
        }
        String at = s.kind().id() + " at " + s.x() + " " + s.floor() + " " + s.z();
        if (share < (s.kind().form() == CaveSites.Form.PLAIN ? STAIR : WHOLE)) bad.add(at + " is only " + (int) (share * 100) + "% cut");
        if (footed < middle * FOOTED) bad.add(at + " has a floor under only " + footed + " of its " + middle + " middle columns");
        if (stop > LEDGE) bad.add(at + ": its way in is blocked:" + in + " (built here: " + end.structureManager().getAllStructuresAt(new BlockPos(s.sx(), s.top() + 6, s.sz())).keySet().stream()
                .map(q -> String.valueOf(end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(q))).toList() + ")");
        return "floor " + s.floor() + ", top " + s.top() + ", " + (int) (share * 100) + "% of " + planned + " columns open, " + footed + " of " + middle + " footed, in the way in:" + in;
    }
}
