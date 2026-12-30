package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.BreathingSlateBlock;
import io.github.rowena151.endoverhaul.under.DeepBreachFeature;
import io.github.rowena151.endoverhaul.under.DrownedReliquary;
import io.github.rowena151.endoverhaul.under.ReliquaryPlan;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The smoke test's Deep Breach check (plan Dec 21): the nearest breach is open from its mouth through the shaft and the
 * Throat, in its biome, with Breathing Slate vents on its ledges and a Void Tears catch pool on its landing slab.
 */
public final class DeepBreachSmoke {
    private DeepBreachSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** The breach nearest the spawn Eyrie (by cell rings), or null. */
    public static CaveSites.Site nearest(ClusterLattice l, int rings) {
        return nearest(l, rings, s -> true);
    }

    /** The nearest one {@code fits} takes, or null. */
    public static CaveSites.Site nearest(ClusterLattice l, int rings, java.util.function.Predicate<CaveSites.Site> fits) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.DEEP_BREACH);
        if (k < 0) return null;
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < rings; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        CaveSites.Site s = sites.site(k, ox + dx, oz + dz);
                        if (s != null && fits.test(s)) return s;
                    }
        return null;
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        CaveSites.Site s = nearest(l, 24);
        require(s != null, "no Deep Breach within 24 cells of the spawn Eyrie");
        double reach = s.kind().reach() + 8;
        for (int cx = (int) (s.x() - reach) >> 4; cx <= (int) (s.x() + reach) >> 4; cx++)
            for (int cz = (int) (s.z() - reach) >> 4; cz <= (int) (s.z() + reach) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // the Throat and the shaft are open on their axis from the lip to the island top
        double[] a0 = CaveSites.axis(s, s.top() + 20);
        int surface = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, (int) Math.floor(a0[0]), (int) Math.floor(a0[1]));
        int shut = 0;
        String first = null;
        for (int y = s.floor(); y < 80; y++) {
            double[] a = CaveSites.axis(s, y);
            var st = end.getBlockState(m.set(Math.floor(a[0]), y, Math.floor(a[1])));
            // open is what a player falls through: air, plants and vines hanging into the shaft (Driftvine from an
            // overhang: biomes follow noise, so an Inverted Shelf's growth can line a breach), the breach's own slate
            if (!st.isAir() && !st.is(ModUnder.BREATHING_SLATE.get()) && !st.is(net.minecraft.tags.BlockTags.REPLACEABLE)
                    && !(st.getCollisionShape(end, m).isEmpty() && st.getFluidState().isEmpty() && !st.is(net.minecraft.world.level.block.Blocks.COBWEB))) {
                shut++;
                if (first == null) first = m.toShortString() + " " + st;
            }
        }
        require(shut <= 2, "the breach at " + s.x() + " " + s.z() + " is shut on its axis in " + shut + " places, first " + first);
        BlockPos mid = BlockPos.containing(CaveSites.axis(s, s.floor() + 4)[0], s.floor() + 4, CaveSites.axis(s, s.floor() + 4)[1]);
        require(end.getBiome(mid).is(UnderBiomes.DEEP_BREACH_KEY), "the Throat at " + mid + " is in " + end.getBiome(mid).unwrapKey().orElse(null));
        // vents on the ledges
        int vents = 0;
        for (int x = s.x() - 24; x <= s.x() + 24; x++)
            for (int z = s.z() - 24; z <= s.z() + 24; z++)
                for (int y = s.top(); y < 90; y++) {
                    var st = end.getBlockState(m.set(x, y, z));
                    if (st.is(ModUnder.BREATHING_SLATE.get()) && st.getValue(BreathingSlateBlock.NATURAL)) vents++;
                }
        require(vents >= 2, "the breach at " + s.x() + " " + s.z() + " has " + vents + " Breathing Slate vents");
        // it can breathe: all its vents are found, and moss lights the wall by each ledge that has one
        var air = io.github.rowena151.endoverhaul.under.BreachBreath.at(end, new BlockPos(s.sx(), 40, s.sz()), 8);
        require(air != null && air.vents() >= io.github.rowena151.endoverhaul.config.UnderConfig.blowLeastVents(), "the breach at " + s.x() + " " + s.z() + " has " + (air == null ? "no breath" : air.vents() + " vents to stop"));
        int lit = 0;
        for (BlockPos v : air.ventSpots()) {
            if (v.getY() > s.kind().breach().mouthFromY()) continue; // those are on the rim
            for (BlockPos q : BlockPos.betweenClosed(v.offset(-3, -3, -3), v.offset(3, 3, 3)))
                if (end.getBlockState(q).is(ModUnder.ABYSS_MOSS.get())) lit++;
        }
        require(lit >= 6, "only " + lit + " Abyss Moss by the ledges' vents of the breach at " + s.x() + " " + s.z() + ": " + air.ventSpots() + ", walls of " + BlockPos.betweenClosedStream(air.ventSpots().get(0).offset(-3, -3, -3), air.ventSpots().get(0).offset(3, 3, 3))
                .map(q -> end.getBlockState(q).getBlock()).collect(java.util.stream.Collectors.groupingBy(q -> q, java.util.stream.Collectors.counting())));
        EndOverhaul.LOGGER.info("SMOKE breach breath: vents {}, mouth {}, {} moss by the ledges", air.ventSpots(), air.shape().mouth(), lit);
        // the catch pool
        double[] c = CaveSites.slabCentre(s);
        BlockPos pool = BlockPos.containing(c[0], CaveSites.slabTop(s), c[1]);
        require(end.getFluidState(pool).getType().isSame(ModFluids.VOID_TEARS.get()) || end.getBlockState(pool).is(ModFluids.VOID_TEARS_BLOCK.get()),
                "no catch pool at " + pool + ": " + end.getBlockState(pool));
        require(end.getBlockState(pool.below(io.github.rowena151.endoverhaul.config.UnderConfig.breachPoolDepth())).isSolidRender(end, pool.below(3)),
                "the catch pool at " + pool + " is not sealed");
        EndOverhaul.LOGGER.info("SMOKE deep breach at {} {} (lip {} r {}, top {}, slab {}, surface {}): {} vents, {} dressed", s.x(), s.z(), s.floor(), (int) s.rx(),
                s.top(), CaveSites.slabTop(s), surface, vents, DeepBreachFeature.DRESSED.size());
    }

    /** A reliquary with each kind of floor in its hall, the nearest of each to the spawn Eyrie. */
    public static void reliquaries(ServerLevel end, ClusterLattice l) {
        for (ReliquaryPlan.Ground g : ReliquaryPlan.Ground.values()) {
            CaveSites.Site s = nearest(l, 24, q -> DrownedReliquary.at(q) && DrownedReliquary.plan(q).ground() == g);
            require(s != null, "no Reliquary with " + g + " within 24 cells of the spawn Eyrie");
            reliquary(end, s);
        }
    }

    /**
     * The Drowned Reliquary at the breach's landing: a Trial Core in its well whose run takes the drowned_reliquary theme, a
     * Trial Vault the core finds, room round the core for a wave, a way on foot from the catch pool down the gallery to the
     * core and both lesser vaults, niches from the lit oldest to the empty newest, and no part of it left out by a chunk.
     */
    static void reliquary(ServerLevel end, CaveSites.Site s) {
        ReliquaryPlan p = DrownedReliquary.plan(s);
        for (int[] q : new int[][] {{-p.left(), ReliquaryPlan.BACK}, {p.right(), ReliquaryPlan.BACK}, {-p.left(), p.front()}, {p.right(), p.front()}, {0, p.hall()}, {0, 0}, {p.right(), p.hall()}, {-p.left(), p.hall()}})
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) end.getChunk((p.wx(q[0], q[1]) >> 4) + i, (p.wz(q[0], q[1]) >> 4) + j, ChunkStatus.FULL, true);
        for (int u = -p.left(); u <= p.right(); u += 8) for (int v = ReliquaryPlan.BACK; v <= p.front(); v += 8) end.getChunk(p.wx(u, v) >> 4, p.wz(u, v) >> 4, ChunkStatus.FULL, true);
        BlockPos core = DrownedReliquary.core(s), vault = DrownedReliquary.vault(s);
        String at = "the Reliquary at " + core + " (" + p.ground() + ", " + p.bays() + " bays)";
        require(end.getBlockState(core).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_CORE.get()), "no Trial Core in " + at + ": " + end.getBlockState(core));
        require(end.getBlockState(vault).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_VAULT.get()), "no Trial Vault in " + at + ": " + end.getBlockState(vault));
        require(end.getBlockEntity(core) instanceof io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity, at + " has a core with no block entity");
        var core0 = (io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity) end.getBlockEntity(core);
        var theme = core0.pickTheme(end, 0.5);
        String biome = end.getBiome(core).unwrapKey().map(k -> k.location().toString()).orElse("?");
        require(theme != null && theme.id().equals("endoverhaul:drowned_reliquary"), at + " (biome " + biome + ") runs " + (theme == null ? "no theme" : theme.id()));
        require(core0.nearestVault(end) != null, at + " has a core that finds no Trial Vault");
        // the waves' ring: at most of the spots 4 to 9 out there is somewhere to stand
        int open = 0, asked = 0;
        for (int a = 0; a < 24; a++)
            for (int d = 4; d <= 9; d++) {
                double t = a * Math.PI / 12;
                BlockPos q = core.offset((int) Math.round(Math.cos(t) * d), 0, (int) Math.round(Math.sin(t) * d));
                asked++;
                for (int y = 2; y >= -3; y--)
                    if (end.getBlockState(q.above(y - 1)).isCollisionShapeFullBlock(end, q.above(y - 1)) && end.getBlockState(q.above(y)).getCollisionShape(end, q.above(y)).isEmpty() && end.getBlockState(q.above(y + 1)).isAir()) {
                        open++;
                        break;
                    }
            }
        require(open * 10 >= asked * 6, at + " is cluttered: " + open + " of " + asked + " ring spots open");
        // on foot from the catch pool's rim
        FootPath feet = new FootPath(end);
        double[] c = CaveSites.slabCentre(s);
        int rim = io.github.rowena151.endoverhaul.config.UnderConfig.breachPoolRadius() + 2;
        FootPath.Spot from = new FootPath.Spot((int) Math.floor(c[0] + Math.cos(ReliquaryPlan.bearing(s)) * rim), CaveSites.slabTop(s) + 1, (int) Math.floor(c[1] + Math.sin(ReliquaryPlan.bearing(s)) * rim), false);
        List<BlockPos> goals = new ArrayList<>(List.of(core, vault));
        for (BlockPos v : DrownedReliquary.lesserVaults(s)) {
            require(end.getBlockEntity(v) instanceof CrackedVaultBlockEntity e && DrownedReliquary.VAULTS.equals(e.loot()), "no Cracked Vault of " + at + " at " + v + ": " + end.getBlockState(v));
            goals.add(v);
        }
        for (BlockPos g : goals) {
            var way = feet.find(from, g, q -> Math.max(Math.abs(q.x() - g.getX()), Math.abs(q.z() - g.getZ())) <= 2 && Math.abs(q.y() - g.getY()) <= 2.5, 60000);
            require(way.path() != null, "no way on foot from " + from + " to " + end.getBlockState(g).getBlock() + " at " + g + " of " + at + "; nearest " + way.best());
        }
        // nobody is pulled out of it: no wild Upfall Cluster's field reaches the core
        for (BlockPos q : BlockPos.betweenClosed(core.offset(-14, 4, -14), core.offset(14, 48, 14)))
            require(!end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get()), "an Upfall Cluster at " + q.toShortString() + " over " + at);
        // every kind of niche is there, the oldest nearest the well
        int kept = 0, empty = 0;
        for (int v = 1; v < p.bays() * ReliquaryPlan.BAY; v += 2)
            for (int u = -4; u <= 4; u += 8)
                for (int y = 2; y <= 4; y += 2) {
                    var st = end.getBlockState(DrownedReliquary.at(p, u, y, v));
                    if (st.is(net.minecraft.world.level.block.Blocks.CYAN_CANDLE)) kept++;
                    else if (st.isAir()) empty++;
                }
        require(kept >= 12 && empty >= 6, at + " has " + kept + " niches with a light and " + empty + " empty");
        EndOverhaul.LOGGER.info("SMOKE Drowned Reliquary {} (biome {}): vault {}, {} of {} ring spots open, {} lights kept, {} niches empty, all on foot from {}", at, biome, vault, open, asked, kept, empty, from);
    }
}
