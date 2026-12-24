package io.github.rowena151.endfilm;

import com.google.gson.JsonObject;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.dragon.DragonData;
import io.github.rowena151.endoverhaul.dragon.WildNest;
import io.github.rowena151.endoverhaul.home.BigHomes;
import io.github.rowena151.endoverhaul.home.Homes;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * Nests for a film. {@code stage.py ask "ragnests 4"}: where the Ragwings' are; the act {@code home} makes one as new for a shot. {@code stage.py ask "nest veilwing"} or {@code "nest elder"}:
 * makes the land of one near the middle of the End, has its nest laid there and tells where it and its Brood Heart are.
 */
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

    private static List<Domain> all(ServerLevel end) {
        ClusterLattice l = EndLattice.get(end.getServer());
        List<Domain> out = new ArrayList<>();
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) out.addAll(l.cluster(i, j).wild());
        out.sort(Comparator.comparingDouble(w -> Math.hypot(w.centerX(), w.centerZ())));
        return out;
    }

    /** The {@code n} nests nearest the middle of the End, each laid if it was not: its middle, its low side, its heart, what lies in it. */
    static String list(ServerLevel end, int n) {
        int e = EndLattice.get(end.getServer()).settings().endScale();
        StringBuilder s = new StringBuilder();
        for (Domain w : all(end)) {
            if (n-- <= 0) break;
            int x = w.centerX() * e, z = w.centerZ() * e;
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
            BlockPos nest = fresh(end, w, "living");
            if (nest == null) {
                s.append(w).append(": no ground\n");
                continue;
            }
            double way = WildNest.way(end.getSeed(), x, z);
            s.append(String.format(Locale.ROOT, "%s: middle %d %d %d, Cell:%dL,Wild:%d, low side toward %.2f %.2f, biome %s, heart %s;", w, x, nest.getY(), z, w.cell().key(), w.wild(),
                    Math.cos(way), Math.sin(way), end.getBiome(nest).getRegisteredName(), Homes.get(end).peek(Homes.ragwing(w.key())).heart().toShortString()));
            for (BlockPos p : BlockPos.betweenClosed(nest.offset(-8, -4, -8), nest.offset(8, 5, 8))) {
                String b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(end.getBlockState(p).getBlock()).getPath();
                if (List.of("hoard_crystal", "first_urn", "purpur_pillar", "end_rod").contains(b)) s.append(' ').append(b).append(' ').append(p.toShortString()).append(';');
            }
            s.append('\n');
        }
        return s.toString();
    }

    /**
     * {@code {"do": "home", "pos": [x, y, z], "state": "living" | "waiting" | "soon"}}: the Ragwing nest there as it was before anybody came: its heart back
     * where it lay, what is gone laid anew, its owner alive, just dead, or dead so long that the next is close. No dragon comes by itself: the shot brings its own.
     */
    static void home(ServerLevel end, JsonObject o) {
        var p = o.getAsJsonArray("pos");
        int e = EndLattice.get(end.getServer()).settings().endScale();
        double x = p.get(0).getAsDouble(), z = p.get(2).getAsDouble();
        Domain w = all(end).stream().min(Comparator.comparingDouble(d -> Math.hypot(d.centerX() * e - x, d.centerZ() * e - z))).orElseThrow();
        if (Math.hypot(w.centerX() * e - x, w.centerZ() * e - z) > 64) throw new IllegalArgumentException("no Ragwing nest there: " + o);
        fresh(end, w, o.has("state") ? o.get("state").getAsString() : "living");
    }

    private static BlockPos fresh(ServerLevel end, Domain w, String state) {
        int e = EndLattice.get(end.getServer()).settings().endScale();
        long now = end.getGameTime();
        var domains = DomainRegistry.get(end.getServer());
        domains.touch(w, now);
        // the game's own dragon, raised since the stage was cleared, goes; and with one on record none is raised again, so the shot's is taken for it (another would be sent away as its double)
        end.getEntities(ModDragon.CLUSTER_DRAGON.get(), d -> d.domainKey() == w.key() && !d.getTags().contains("film")).forEach(net.minecraft.world.entity.Entity::discard);
        DragonData.get(end.getServer()).setDragon(w.key(), new UUID(0, w.key()));
        Homes homes = Homes.get(end);
        var old = homes.peek(Homes.ragwing(w.key()));
        if (old != null && old.heart() != null) end.setBlock(old.heart(), Blocks.AIR.defaultBlockState(), 2);
        // a new heart in the same place would wait for the old one's next beat before it shows whose it is
        end.getBlockTicks().clearArea(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(new BlockPos(w.centerX() * e - 12, 0, w.centerZ() * e - 12), new BlockPos(w.centerX() * e + 12, 160, w.centerZ() * e + 12)));
        homes.forget(Homes.ragwing(w.key()));
        BlockPos nest = WildNest.lay(end, w.centerX() * e, w.centerZ() * e);
        if (nest == null) return null;
        BigHomes.ragwing(end, w.key(), nest);
        var is = domains.peek(w.key());
        if (state.equals("living")) {
            if (is.state() != DomainState.ACTIVE) domains.setState(w, DomainState.ACTIVE, now);
        } else {
            long since = now - (state.equals("soon") ? Math.round(EndOverhaulConfig.wildReturnTicks() * 0.98) : 0);
            domains.restore(w.key(), new DomainRegistry.Entry(DomainState.SLAIN, is.firstSeen(), since, is.seed()));
        }
        return nest;
    }
}
