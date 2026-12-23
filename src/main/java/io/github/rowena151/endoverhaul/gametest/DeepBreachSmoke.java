package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.BreathingSlateBlock;
import io.github.rowena151.endoverhaul.under.DeepBreachFeature;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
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
                        if (s != null) return s;
                    }
        return null;
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        CaveSites.Site s = nearest(l, 24);
        require(s != null, "no Deep Breach within 24 cells of the spawn Eyrie");
        double reach = s.kind().reach() + io.github.rowena151.endoverhaul.under.DrownedReliquary.extent() + 8; // the Reliquary reaches past the breach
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
        reliquary(end, s);
    }

    /**
     * The Drowned Reliquary at the breach's landing: a Trial Core on its dais whose run takes the drowned_reliquary theme, a
     * Trial Vault the core finds, an open hall round the core (the waves' ring has room) and a way in from the slab.
     */
    static void reliquary(ServerLevel end, CaveSites.Site s) {
        BlockPos core = io.github.rowena151.endoverhaul.under.DrownedReliquary.core(s), vault = io.github.rowena151.endoverhaul.under.DrownedReliquary.vault(s);
        require(end.getBlockState(core).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_CORE.get()),
                "no Trial Core in the Drowned Reliquary at " + core + ": " + end.getBlockState(core));
        // The dais' four corner lights: all of them or (quiet) none, whichever chunks it lies across.
        int lights = 0;
        for (int[] q : new int[][] {{-1, -1}, {1, 1}, {-1, 1}, {1, -1}})
            if (end.getBlockState(core.offset(q[0], -1, q[1])).is(io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT.get())) lights++;
        require(lights == 0 || lights == 4, "the Reliquary's dais at " + core + " has " + lights + " of its 4 lights");
        require(end.getBlockState(vault).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_VAULT.get()),
                "no Trial Vault in the Drowned Reliquary at " + vault + ": " + end.getBlockState(vault));
        var be = end.getBlockEntity(core);
        require(be instanceof io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity, "the Reliquary's core at " + core + " has no block entity: " + be);
        var core0 = (io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity) be;
        var theme = core0.pickTheme(end, 0.5);
        String biome = end.getBiome(core).unwrapKey().map(k -> k.location().toString()).orElse("?");
        require(theme != null && theme.id().equals("endoverhaul:drowned_reliquary"),
                "the Reliquary's core at " + core + " (biome " + biome + ") runs " + (theme == null ? "no theme" : theme.id()));
        require(core0.nearestVault(end) != null, "the Reliquary's core at " + core + " finds no Trial Vault");
        // the waves' ring: most of the spots 4-9 out have two blocks of air over a floor
        int open = 0, asked = 0;
        for (int a = 0; a < 24; a++) {
            double t = a * Math.PI / 12;
            for (int d = 4; d <= 9; d += 5) {
                BlockPos q = core.offset((int) Math.round(Math.cos(t) * d), 0, (int) Math.round(Math.sin(t) * d));
                asked++;
                if (end.getBlockState(q).isAir() && end.getBlockState(q.above()).isAir()) open++;
            }
        }
        require(open * 10 >= asked * 7, "the Reliquary at " + core + " is cluttered: " + open + " of " + asked + " ring spots open");
        // the door: from the catch pool's side, the slab's top meets the hall's steps
        double[] sc = CaveSites.slabCentre(s);
        int[] c = io.github.rowena151.endoverhaul.under.DrownedReliquary.centre(s);
        double t = Math.atan2(sc[1] - c[1] - 0.5, sc[0] - c[0] - 0.5);
        int R = io.github.rowena151.endoverhaul.config.UnderConfig.reliquaryRadius();
        BlockPos door = BlockPos.containing(c[0] + 0.5 + Math.cos(t) * (R + 1), CaveSites.slabTop(s) + 1, c[1] + 0.5 + Math.sin(t) * (R + 1));
        require(end.getBlockState(door).isAir() && end.getBlockState(door.above()).isAir(), "the Reliquary's door at " + door + " is shut: " + end.getBlockState(door));
        // the floor: tiled, with the channel ring and a few puddles wet, never flooded (each of its rolls a fresh draw)
        int floorY = c[2], channel = io.github.rowena151.endoverhaul.config.UnderConfig.reliquaryChannelRadius(), cells = 0, wet = 0, mossy = 0;
        for (int dx = -R; dx <= R; dx++)
            for (int dz = -R; dz <= R; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 3.5 || d > R - 1 || Math.abs(d - channel) < 1.2) continue;
                var b = end.getBlockState(new BlockPos(c[0] + dx, floorY, c[1] + dz));
                cells++;
                if (b.getFluidState().isSource()) wet++;
                else if (b.is(io.github.rowena151.endoverhaul.registry.ModUnder.ABYSS_MOSS.get())) mossy++;
            }
        require(cells > 20 && wet * 5 < cells, "the Reliquary's floor at " + core + " is flooded: " + wet + " of " + cells + " cells are tears");
        require(cells - wet - mossy > cells / 3, "the Reliquary's floor at " + core + " is hardly tiled: " + mossy + " moss, " + wet + " tears of " + cells);
        EndOverhaul.LOGGER.info("SMOKE Drowned Reliquary at {} (biome {}, theme {}): vault {}, {} of {} ring spots open, door {}, floor {} wet {} moss of {} ({} built)",
                core, biome, theme.id(), vault, open, asked, door, wet, mossy, cells, DeepBreachFeature.RELIQUARIES.size());
    }
}
