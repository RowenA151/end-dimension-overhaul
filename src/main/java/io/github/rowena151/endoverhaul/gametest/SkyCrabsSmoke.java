package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.SkyCrabs;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/** Whether the sky's real islands have ground for Knucklebones, and whether they come to the bones (docs/22). */
final class SkyCrabsSmoke {
    private SkyCrabsSmoke() {}

    private static final int TRIES = 60;

    static void check(ServerLevel end, ClusterLattice l, Cluster spawn) {
        SkyLayout.Roost r = SkyLayout.roost(l, SkyConfig.layout(), spawn);
        SkyLayout.Crag main = r.crags().stream().filter(SkyLayout.Crag::main).findFirst().orElseThrow();
        look(end, "High Roost", main.x(), main.z());
        int[] brood = SkyLayout.broodNear(l, SkyConfig.layout(), main.x(), main.z());
        for (int far = 0; brood == null && far < 40; far++) brood = SkyLayout.broodNear(l, SkyConfig.layout(), main.x() + Math.cos(far) * far * 40, main.z() + Math.sin(far) * far * 40);
        if (brood == null) throw new IllegalStateException("no brood rock near the Roost");
        look(end, "brood rock", brood[0], brood[2]);
    }

    /** In {@link #TRIES} goes round (x, z): spots found, all on solid ground in a sky biome, and at least a third of them within a cube of bone. */
    private static void look(ServerLevel end, String what, int x, int z) {
        for (int cx = (x - 24) >> 4; cx <= (x + 24) >> 4; cx++) for (int cz = (z - 24) >> 4; cz <= (z + 24) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        int found = 0, bones = 0;
        for (int i = 0; i < TRIES; i++) {
            BlockPos p = SkyCrabs.spot(end, new Vec3(x, 0, z), SkyConfig.biomeBottom(), q -> SkySpawner.skyBiome(end, q) != null);
            if (p == null) continue;
            found++;
            if (!end.getBlockState(p.below()).isSolid()) throw new IllegalStateException(what + ": nothing to stand on at " + p);
            if (BlockPos.betweenClosedStream(p.offset(-15, -15, -15), p.offset(15, 15, 15)).anyMatch(q -> end.getBlockState(q).is(Blocks.BONE_BLOCK))) bones++;
        }
        EndOverhaul.LOGGER.info("SMOKE Knucklebones, {} at {} {}: {} of {} found ground, {} of them by bones", what, x, z, found, TRIES, bones);
        if (found < TRIES * 3 / 4) throw new IllegalStateException(what + ": only " + found + " of " + TRIES + " found ground");
        if (bones * 3 < found) throw new IllegalStateException(what + ": only " + bones + " of " + found + " came to the bones");
    }
}
