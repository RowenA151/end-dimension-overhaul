package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.under.WeepingGrottoFeature;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's Weeping Grotto check (plan Dec 21): the nearest grotto is hollow, in its biome, with a sealed tear pool on Void Slate. */
public final class WeepingGrottoSmoke {
    private WeepingGrottoSmoke() {}

    /** Whether the grotto's Cistern lies sealed behind its mark. */
    private static boolean cistern(ServerLevel end, CaveSites.Site s) {
        BlockPos[] at = WeepingGrottoFeature.cisternSpot(s);
        boolean there = at != null && end.getBlockState(at[1]).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get());
        if (there) require(io.github.rowena151.endoverhaul.crawler.SeamCaches.closed(end, at[1], at[0]), "the Cistern at " + at[1] + " lies open");
        else EndOverhaul.LOGGER.info("SMOKE weeping grotto at {} {}: no Cistern (planned {})", s.x(), s.z(), at == null ? null : at[0]);
        return there;
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** Grottos past the nearest whose pools are looked at. */
    private static final int MORE = Integer.getInteger("endoverhaul.grottos", 3);

    /** Whether the tears at {@code p} have an open side to run out of (the smoke test runs in one tick, before they would flow). */
    private static boolean spills(ServerLevel end, BlockPos p) {
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos q = p.relative(d);
            var st = end.getBlockState(q);
            if (st.getFluidState().isEmpty() && st.getCollisionShape(end, q).isEmpty()) return true;
        }
        return false;
    }

    /** Whether tears fall from a source over the ground down the grotto's way in to one of its pools, unbroken, and lift what is in them. */
    private static boolean weeps(ServerLevel end, CaveSites.Site s) {
        var tears = ModFluids.VOID_TEARS_BLOCK.get();
        for (int x = s.sx() - 3; x <= s.sx() + 3; x++)
            for (int z = s.sz() - 3; z <= s.sz() + 3; z++) {
                BlockPos p = new BlockPos(x, s.top() + 2, z);
                if (!end.getBlockState(p).is(tears)) continue;
                int up = p.getY(), down = p.getY();
                while (end.getBlockState(p.atY(up + 1)).is(tears)) up++;
                while (end.getBlockState(p.atY(down - 1)).is(tears)) down--;
                require(end.getFluidState(p.atY(up)).isSource() && end.getFluidState(p.atY(down)).isSource(), "the fall at " + p + " runs from " + up + " to " + down + " with no source at an end");
                require(io.github.rowena151.endoverhaul.fen.VoidTearsLift.sealed(end, p.atY(up)) && io.github.rowena151.endoverhaul.fen.VoidTearsLift.fall(end, p, 3), "the fall at " + p + " does not lift");
                require(io.github.rowena151.endoverhaul.fen.VoidTearsLift.shutAbove(end, p), "the source at " + p.atY(up) + " is not shut in");
                EndOverhaul.LOGGER.info("SMOKE weeping grotto at {} {} {}: tears fall {} blocks", s.x(), s.floor(), s.z(), up - down);
                return true;
            }
        EndOverhaul.LOGGER.info("SMOKE weeping grotto at {} {} {}: no fall", s.x(), s.floor(), s.z());
        return false;
    }

    /** Beside someone standing in a grotto a Tear Cube comes up in its pools. */
    private static void comesAlive(ServerLevel end, CaveSites.Site s) {
        if (end.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
        p.moveTo(s.x() + 0.5, s.floor() + 4, s.z() + 0.5);
        java.util.List<net.minecraft.world.entity.Mob> all = new java.util.ArrayList<>();
        int tries = 0;
        // a frog in a chunk whose creatures are still hidden isn't counted, and then only more frogs come
        int cx = s.x() >> 4, cz = s.z() >> 4;
        TestChunks.force(end, cx - 2, cz - 2, cx + 2, cz + 2);
        // a cube comes up by chance: on until one does
        for (boolean cube = false; tries < 20000 && !cube; tries++)
            for (var m : io.github.rowena151.endoverhaul.pond.TearPondSpawner.trySpawnNear(end, p, false)) {
                all.add(m);
                cube |= m instanceof io.github.rowena151.endoverhaul.pond.TearCube;
            }
        // the cap itself is tested on a ticking level (WeepingGrottoGameTests)
        long cubes = all.stream().filter(m -> m instanceof io.github.rowena151.endoverhaul.pond.TearCube).count();
        EndOverhaul.LOGGER.info("SMOKE weeping grotto: {} came up in {} tries, {} of them cubes", all.size(), tries, cubes);
        all.forEach(net.minecraft.world.entity.Entity::discard);
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) end.setChunkForced(cx + i, cz + j, false);
        require(cubes > 0, "no Tear Cube came up in the grotto at " + s.x() + " " + s.z());
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.WEEPING_GROTTO);
        require(k >= 0, "no weeping_grotto cave kind");
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        CaveSites.Site s = null;
        for (int r = 0; r < 24 && s == null; r++)
            for (int dx = -r; dx <= r && s == null; dx++)
                for (int dz = -r; dz <= r && s == null; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) s = sites.site(k, ox + dx, oz + dz);
        require(s != null, "no Weeping Grotto within 24 cells of the spawn Eyrie");
        for (int cx = (s.x() - 32) >> 4; cx <= (s.x() + 32) >> 4; cx++)
            for (int cz = (s.z() - 32) >> 4; cz <= (s.z() + 32) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos mid = new BlockPos(s.x(), s.floor() + 4, s.z());
        var biome = end.getBiome(mid);
        require(biome.is(ResourceKey.create(Registries.BIOME, EndOverhaul.id("weeping_grotto"))), "the grotto at " + mid + " is in " + biome.unwrapKey().orElse(null));
        int open = 0, pools = 0, sealedPools = 0;
        String spill = null;
        for (int x = s.x() - 24; x <= s.x() + 24; x++)
            for (int z = s.z() - 24; z <= s.z() + 24; z++) {
                var c = WeepingGrottoFeature.cell(s, x, z);
                if (c.kind() == WeepingGrottoFeature.Kind.OUTSIDE || c.kind() == WeepingGrottoFeature.Kind.ROCK) continue;
                BlockPos above = new BlockPos(x, c.top() + 2, z);
                if (end.getBlockState(above).isAir()) open++;
                if (c.kind() != WeepingGrottoFeature.Kind.POOL) continue;
                BlockPos p = new BlockPos(x, c.top() + 1, z);
                if (!end.getBlockState(p).is(ModFluids.VOID_TEARS_BLOCK.get())) continue;
                pools++;
                if (spill == null && spills(end, p)) spill = p.toShortString();
                if ((end.getBlockState(p.below()).is(ModGround.VOID_SLATE.get()) || end.getBlockState(p.below()).getBlock().toString().contains("void_froglight"))
                        && io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.sealed(end, p)) sealedPools++;
            }
        if (open <= 50) {
            StringBuilder col = new StringBuilder();
            var island = end.registryAccess().registryOrThrow(Registries.DENSITY_FUNCTION).get(EndOverhaul.id("end/island_solid"));
            if (island != null)
                for (int y = s.floor() - 8; y <= s.top() + 16; y += 4)
                    col.append("d").append(y).append('=').append(String.format("%.2f", island.compute(
                            new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(s.x(), y, s.z())))).append(' ');
            for (int y = s.floor() - 6; y <= s.top() + 40; y += 2) {
                var b = end.getBlockState(new BlockPos(s.x(), y, s.z()));
                col.append(y).append('=').append(b.isAir() ? "." : b.getBlock().builtInRegistryHolder().key().location().getPath()).append(' ');
            }
            int surface = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, s.x(), s.z());
            require(false, "the grotto at " + mid + " (top " + s.top() + ", shaft " + s.sx() + " " + s.sz() + ", surface " + surface
                    + ") is not hollow (" + open + " open columns); centre column: " + col);
        }
        require(pools > 0, "no tear pool on the Weeping Stair at " + mid);
        require(spill == null, "a pool spills sideways at " + spill + " in the grotto at " + mid);
        require(sealedPools == pools, sealedPools + " of " + pools + " pools are sealed at " + mid);
        comesAlive(end, s);
        int falls = 0, cisterns = cistern(end, s) ? 1 : 0;
        if (weeps(end, s)) falls++;
        // and the next ones out: a grotto's floor rises where its island's underside does, and no pool may spill there
        int more = 0;
        for (int r = 0; r <= 24 && more < MORE; r++)
            for (int dx = -r; dx <= r && more < MORE; dx++)
                for (int dz = -r; dz <= r && more < MORE; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    CaveSites.Site t = sites.site(k, ox + dx, oz + dz);
                    if (t == null || t.equals(s)) continue;
                    more++;
                    for (int cx = (t.x() - 32) >> 4; cx <= (t.x() + 32) >> 4; cx++)
                        for (int cz = (t.z() - 32) >> 4; cz <= (t.z() + 32) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
                    if (weeps(end, t)) falls++;
                    if (cistern(end, t)) cisterns++;
                    int raised = 0, held = 0;
                    for (int x = t.x() - 24; x <= t.x() + 24; x++)
                        for (int z = t.z() - 24; z <= t.z() + 24; z++) {
                            var c = WeepingGrottoFeature.cell(t, x, z);
                            if (c.kind() != WeepingGrottoFeature.Kind.POOL) continue;
                            BlockPos p = new BlockPos(x, c.top() + 1, z);
                            if (!end.getBlockState(p).is(ModFluids.VOID_TEARS_BLOCK.get())) {
                                raised++;
                                continue;
                            }
                            held++;
                            require(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.sealed(end, p) && !spills(end, p), "a pool spills at " + p.toShortString() + " in the grotto at " + t.x() + "," + t.floor() + "," + t.z());
                        }
                    EndOverhaul.LOGGER.info("SMOKE weeping grotto {} further at {} {} {}: {} sealed pools, {} left as rock", more, t.x(), t.floor(), t.z(), held, raised);
                }
        EndOverhaul.LOGGER.info("SMOKE weeping grotto: a sealed Cistern in {} of {}", cisterns, more + 1);
        require(cisterns * 2 >= more + 1, "a Cistern in only " + cisterns + " of " + (more + 1) + " grottos");
        EndOverhaul.LOGGER.info("SMOKE weeping grotto: tears fall down the way in of {} of {}", falls, more + 1);
        require(!io.github.rowena151.endoverhaul.config.UnderConfig.grottoWeepFalls() || falls * 4 >= (more + 1) * 3, "tears fall down the way in of only " + falls + " of " + (more + 1) + " grottos");
        EndOverhaul.LOGGER.info("SMOKE weeping grotto at {} (r {}, floor {}, top {}): {} open columns, {} sealed pools, {} dressed so far",
                mid, (int) s.rx(), s.floor(), s.top(), open, pools, WeepingGrottoFeature.DRESSED.size());
    }
}
