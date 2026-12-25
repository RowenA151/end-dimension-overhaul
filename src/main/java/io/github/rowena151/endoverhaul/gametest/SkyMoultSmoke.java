package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyMoultConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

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
        Set<ChunkPos> all = new LinkedHashSet<>();
        for (int cx = (m.x() - r) >> 4; cx <= (m.x() + r) >> 4; cx++) for (int cz = (m.z() - r) >> 4; cz <= (m.z() + r) >> 4; cz++) all.add(new ChunkPos(cx, cz));
        long t0 = System.nanoTime();
        CityLoadSmoke.load(end, all, "the Moult");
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
        // the True Wyrm is called from the jaws (docs/25): room there to stand and to put an End Crystal on a block of Obsidian
        int[] j = m.jaws();
        require(j != null, "the nearest Moult has no Great Skin");
        BlockPos jaws = new BlockPos(j[0], j[1], j[2]);
        long stand = BlockPos.betweenClosedStream(jaws.offset(-5, -4, -5), jaws.offset(5, 4, 5)).filter(b -> end.getBlockState(b).isFaceSturdy(end, b, net.minecraft.core.Direction.UP)
                && end.isEmptyBlock(b.above()) && end.isEmptyBlock(b.above(2)) && end.isEmptyBlock(b.above(3))).count();
        require(stand >= 6, "only " + stand + " places to stand in the Great Skin's jaws at " + jaws);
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
        rasps(end, m);
        EndOverhaul.LOGGER.info("SMOKE Moult at {} {}: {} needles, {} of {} skin blocks, {} ms a chunk, tail {}, jaws {} with {} places to stand, {} of {} cut skins grown back", m.x(), m.z(), m.needles().size(),
                there, planned, String.format("%.1f", ms), java.util.Arrays.toString(m.tail()), java.util.Arrays.toString(m.jaws()), stand, hung, cut);
    }

    /** Three Rasps left to themselves for four minutes: they lie, run and glide, and are never found in the rock or off in the void. */
    private static void rasps(ServerLevel end, SkyMoult.Moult m) {
        int[] modes = new int[5];
        for (int i = 0; i < 3; i++) {
            int[] s = m.seats().get(i % m.seats().size());
            Rasp r = ModMoult.RASP.get().create(end);
            r.setPos(s[0] + 0.5, s[1] + 2, s[2] + 0.5);
            require(r.cling(r.position(), new Vec3(0, -4, 0)), "a Rasp finds no hold on the seat at " + java.util.Arrays.toString(s));
            r.setPersistenceRequired();
            r.setSilent(true);
            for (int t = 0; t < 4800; t++) {
                r.tick();
                modes[r.mode()]++;
                BlockPos in = BlockPos.containing(r.position().add(0, r.getBbHeight() / 2, 0));
                require(!r.isRemoved() && (!end.getBlockState(in).isSolidRender(end, in)), "after " + t + " ticks a Rasp is in the rock at " + in + ", mode " + r.mode());
                require(r.getY() > SkyConfig.biomeBottom() - 40, "a Rasp fell off the Moult: " + r.position());
            }
        }
        EndOverhaul.LOGGER.info("SMOKE Rasps: ticks lying {}, running {}, gliding {}", modes[Rasp.LYING], modes[Rasp.RUNNING], modes[Rasp.GLIDING]);
        require(modes[Rasp.RUNNING] > 100 && modes[Rasp.GLIDING] > 60 && modes[Rasp.LYING] > modes[Rasp.GLIDING], "Rasps do not run and glide as they should: " + java.util.Arrays.toString(modes));
    }

    private static void require(boolean ok, String why) {
        if (!ok) throw new IllegalStateException(why);
    }
}
