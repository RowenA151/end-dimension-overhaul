package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Lattice-driven structure placement. The game-test server ignores data-pack dimension overrides (it bakes the flat
 * preset with no data-pack dimensions), so the gutted End itself is checked by {@code ./gradlew runSmokeTest}.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WorldgenGameTests {
    private WorldgenGameTests() {}

    /** Game-test worlds are superflat, so check the stronghold set's placement against the lattice directly. */
    @GameTest(template = "empty")
    public static void strongholdsUseLatticePlacement(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var set = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
                .get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("strongholds"));
        h.assertTrue(set != null && set.placement() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterStructurePlacement,
                "strongholds do not use the cluster placement: " + (set == null ? null : set.placement()));
        ClusterLattice l = EndLattice.get(server);
        var p = (io.github.rowena151.endoverhaul.worldgen.ClusterStructurePlacement) set.placement();
        for (int i = -3; i <= 3; i++)
            for (int j = -3; j <= 3; j++) {
                Cluster c = l.cluster(i, j);
                int cx = c.centerX() >> 4, cz = c.centerZ() >> 4;
                var chunk = p.getPotentialStructureChunk(l.seed(), cx, cz);
                h.assertTrue(chunk.x == cx && chunk.z == cz, "cluster " + c.cell() + " stronghold chunk " + chunk + " != " + cx + "," + cz);
            }
        h.succeed();
    }
}
