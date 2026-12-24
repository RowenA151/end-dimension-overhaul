package io.github.rowena151.endfilm;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** {@code stage.py ask "nest veilwing"} or {@code "nest elder"}: makes the land of one near the middle of the End, has its nest laid there and tells where it and its Brood Heart are. */
final class Nests {
    private Nests() {}

    static String lay(ServerLevel end, String whose) {
        BlockPos nest = null, heart = null;
        if (whose.equals("veilwing")) {
            for (int k = 0; k < 9 && nest == null; k++)
                for (int[] s : SkyHomes.islands(end, k % 3 - 1, k / 3 - 1)) {
                    load(end, s[0], s[2], 4);
                    nest = SkyHomes.layVeilwing(end, k % 3 - 1, k / 3 - 1);
                    if (nest != null) break;
                }
            if (nest != null) heart = SkyHomes.veilwing(end, nest.getX(), nest.getZ()).heart();
        } else {
            ClusterLattice l = EndLattice.get(end.getServer());
            int[] at = SkyLayout.roost(l, SkyConfig.layout(), l.cluster(0, 0)).nest();
            load(end, at[0], at[2], 2);
            heart = SkyHomes.layPerch(end, at[0], at[2]);
            nest = new BlockPos(at[0], at[1] + 1, at[2]);
        }
        return heart == null ? "no nest there" : "nest [" + nest.toShortString() + "] heart [" + heart.toShortString() + "]";
    }

    /** {@code {"do": "land", "at": tag, "nest": [x, y, z]}}: the Veilwing of that tag lives in the nest there and comes down on it. Server thread. */
    static void land(ServerLevel end, String tag, BlockPos nest) {
        for (var e : end.getAllEntities())
            if (e instanceof SkyDragon d && d.getTags().contains(tag)) {
                d.keepTo(nest.below(), SkyLayout.NEST);
                d.comeDown(end);
            }
    }

    private static void load(ServerLevel end, int x, int z, int r) {
        for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
    }
}
