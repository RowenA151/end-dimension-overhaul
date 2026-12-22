package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyMoultConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The Moult (docs/22) in a real world: the one nearest the spawn Eyrie, as generated, and a Veilwing's visit to it. */
final class SkyMoultSmoke {
    private SkyMoultSmoke() {}

    static void check(ServerLevel end, ClusterLattice lattice, Cluster spawn) {
        var sky = SkyConfig.layout();
        int e = lattice.settings().endScale();
        List<SkyMoult.Moult> near = SkyMoult.around(lattice, sky, spawn.centerX() * e, spawn.centerZ() * e, 6);
        require(!near.isEmpty(), "no Moult within 6 cells of the spawn Eyrie");
        SkyMoult.Moult m = near.get(0);
        int r = sky.moult().radius(), planned = 0, there = 0, chunks = 0;
        long t0 = System.nanoTime();
        for (int cx = (m.x() - r) >> 4; cx <= (m.x() + r) >> 4; cx++)
            for (int cz = (m.z() - r) >> 4; cz <= (m.z() + r) >> 4; cz++, chunks++) {
                end.getChunk(cx, cz, ChunkStatus.FULL, true);
                for (int[] b : m.skins(cx << 4, cz << 4)) {
                    planned++;
                    if (end.getBlockState(new BlockPos(b[0], b[1], b[2])).is(ModMoult.DRAGON_SLOUGH.get())) there++;
                }
            }
        double ms = (System.nanoTime() - t0) / 1e6 / chunks;
        require(planned > 2500 && there >= planned * 0.98, "of " + planned + " skin blocks planned, " + there + " hang at the Moult at " + m.x() + "," + m.z());
        for (int[] seat : m.seats()) {
            BlockPos at = new BlockPos(seat[0], seat[1], seat[2]);
            require(end.getBlockState(at).is(Blocks.END_STONE) || BuiltInRegistries.BLOCK.getKey(end.getBlockState(at).getBlock()).equals(EndOverhaul.id("void_slate")), "no rock at a dragon's seat " + at + ": " + end.getBlockState(at));
            require("moult".equals(end.getBiome(at).unwrapKey().map(k -> k.location().getPath()).orElse("?")), "the seat " + at + " is not in the Moult's biome");
        }
        for (int[] u : m.urns()) {
            BlockPos at = new BlockPos(u[0], u[1], u[2]);
            require(end.getBlockEntity(at) != null, "no urn in the Great Skin's throat at " + at + ": " + end.getBlockState(at));
        }
        // cut skins away round a seat; the dragon that moults there hangs new ones in the gaps, and nowhere else
        int[] s = m.seats().get(0);
        BlockPos seat = new BlockPos(s[0], s[1] + 1, s[2]);
        int cut = 0;
        for (int[] b : m.skins(s[0] >> 4 << 4, s[2] >> 4 << 4)) {
            if (cut >= 30) break;
            if (end.removeBlock(new BlockPos(b[0], b[1], b[2]), false)) cut++;
        }
        SkyDragon d = ModSkyLife.SKY_DRAGON.get().create(end);
        d.moveTo(seat.getX() + 0.5, seat.getY(), seat.getZ() + 0.5, 0, 0);
        int hung = d.moult(end, m);
        d.discard();
        int want = Math.min(cut, SkyMoultConfig.renewBlocks());
        require(cut > 0 && hung >= want, "of " + cut + " skins cut away the dragon hung " + hung);
        require(hung <= cut + (planned - there), "the dragon hung " + hung + " skins, more than were gone");
        EndOverhaul.LOGGER.info("SMOKE Moult at {} {}: {} needles, {} of {} skin blocks, {} ms a chunk, tail {}, jaws {}, {} of {} cut skins grown back", m.x(), m.z(), m.needles().size(),
                there, planned, String.format("%.1f", ms), java.util.Arrays.toString(m.tail()), java.util.Arrays.toString(m.jaws()), hung, cut);
    }

    private static void require(boolean ok, String why) {
        if (!ok) throw new IllegalStateException(why);
    }
}
