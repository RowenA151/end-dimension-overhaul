package io.github.rowena151.endfilm;

import io.github.rowena151.endoverhaul.boneshoals.BoneBreath;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.gametest.BoneShoalsSmoke;
import io.github.rowena151.endoverhaul.gametest.DeepLayerSmoke;
import io.github.rowena151.endoverhaul.gametest.HangingWatersSmoke;
import io.github.rowena151.endoverhaul.gametest.HushedShoalsSmoke;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.Crag;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import io.github.rowena151.endoverhaul.under.HushCharge;
import io.github.rowena151.endoverhaul.under.SunkRing;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The deep void for the stage: where its places are ({@code stage.py ask deep}), and its two slow things told when to happen. */
final class Deeps {
    private Deeps() {}

    /** The nearest of each to the spawn Eyrie, from the seed alone: no land is made. */
    static String places(MinecraftServer server) {
        ClusterLattice l = EndLattice.get(server);
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale(), x = c.centerX() * e, z = c.centerZ() * e;
        StringBuilder out = new StringBuilder();
        DeepLayer layer = DeepLayerDensity.layer(l);
        int found = 0;
        for (int r = 0; r < 60 && found < 6; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || found >= 6) continue;
                    for (DeepLayer.Slab s : layer.spoutsIn((x >> 4) + dx, (z >> 4) + dz)) {
                        say(out, "tearspout %d %d, crown %d, its shoal's middle %.0f %.0f %.0f, radius %.0f%s", s.sx(), s.sz(), s.crown(), s.x(), s.top(), s.z(), s.r(), s.great() ? ", great" : "");
                        found++;
                    }
                }
        for (Crag.Kind k : Crag.Kind.values()) {
            var s = DeepLayerSmoke.nearestCrag(l, k, 1500);
            if (s != null) say(out, "crag %s %.0f %d %.0f, radius %.0f", k, s.crag().x(), s.y(), s.crag().z(), s.crag().r());
        }
        var cairn = HangingWatersSmoke.nearestCairn(l);
        if (cairn != null) {
            var col = HangingWatersSource.column(l, cairn.x(), cairn.z());
            say(out, "cairn %d %d %d, water %d to %d", cairn.x(), cairn.floor(), cairn.z(), col.bottom, col.top);
        }
        var bell = HangingWatersSmoke.nearestBell(l);
        if (bell != null) say(out, "bell %d %d, crown %d, mouth %d, air to %d, radius %.0f, door bearing %.2f", bell.x(), bell.z(), bell.crown(), bell.mouth(), bell.air(), bell.r(), bell.door());
        BlockPos fall = HangingWatersSmoke.nearest(l, 2, q -> q.falls() && q.upperDepth > 5 && q.depth > 4);
        if (fall != null) {
            var col = HangingWatersSource.column(l, fall.getX(), fall.getZ());
            say(out, "fall %d %d, from %d down to %d, lower water %d to %d", fall.getX(), fall.getZ(), col.fallTop, col.fallBottom, col.bottom, col.top);
        }
        var shoal = HushedShoalsSmoke.nearest(l, 18);
        if (shoal != null) say(out, "hushed shoal %.0f %.0f %.0f, radius %.0f", shoal.x(), shoal.top(), shoal.z(), shoal.r());
        var ring = HushedShoalsSmoke.nearestRing(l, 1500);
        if (ring != null) say(out, "ring %d %d %d, gap bearing %.2f, urns %s", ring.x(), ring.floor(), ring.z(), ring.gap(), ring.urns().stream().map(BlockPos::toShortString).toList());
        Dragonfall.Site s = BoneShoalsSmoke.nearest(l);
        if (s != null) {
            DragonBones b = DragonfallSource.bones(l, s);
            say(out, "bones middle %.0f %.0f, skull faces %.3f %.3f, side %d, mouth %.1f %.1f %.1f, brain case %s", s.x(), s.z(), b.facing()[0], b.facing()[1], s.side(), b.mouth()[0], b.mouth()[1], b.mouth()[2],
                    java.util.Arrays.toString(b.room()));
            for (int u = -100; u <= 100; u += 20) say(out, "  spine %d: %.0f %.0f", u, s.wx(u, 0), s.wz(u, 0));
        }
        return out.toString();
    }

    private static void say(StringBuilder out, String line, Object... with) {
        out.append(String.format(Locale.ROOT, line, with)).append('\n');
    }

    /** Where round (x, z) there is room to swim: 13 by 13 blocks of water and 5 high, with rock not far under it; the highest first. */
    static String water(ServerLevel end, int x, int z, int r) {
        StringBuilder out = new StringBuilder();
        for (int y = -22; y > -48; y--)
            for (int px = x - r; px <= x + r; px += 3)
                for (int pz = z - r; pz <= z + r; pz += 3) {
                    boolean open = true;
                    for (BlockPos p : BlockPos.betweenClosed(px - 6, y - 2, pz - 6, px + 6, y + 2, pz + 6))
                        if (!end.getBlockState(p).is(Blocks.WATER)) {
                            open = false;
                            break;
                        }
                    if (!open) continue;
                    int down = 3;
                    while (down < 12 && end.getBlockState(new BlockPos(px, y - down, pz)).is(Blocks.WATER)) down++;
                    boolean floor = end.getBlockState(new BlockPos(px, y - down, pz)).isSolidRender(end, BlockPos.ZERO);
                    say(out, "%d %d %d, %s %d under", px, y, pz, floor ? "rock" : "no floor", down);
                }
        return out.toString();
    }

    /** The ground nearest y, every {@code step} blocks to {@code r} from (x, z): a row for each z. */
    static String heights(ServerLevel end, int x, int y, int z, int r, int step) {
        StringBuilder out = new StringBuilder(String.format(Locale.ROOT, "x from %d every %d\n", x - r, step));
        for (int pz = z - r; pz <= z + r; pz += step) {
            out.append(pz).append(':');
            for (int px = x - r; px <= x + r; px += step) {
                int best = -99;
                for (int py = y - 12; py <= y + 12; py++) {
                    BlockPos p = new BlockPos(px, py, pz);
                    if (end.getBlockState(p).getCollisionShape(end, p).isEmpty() && !end.getBlockState(p.below()).getCollisionShape(end, p.below()).isEmpty() && Math.abs(py - y) < Math.abs(best - y)) best = py;
                }
                out.append(best == -99 ? "    ." : String.format(Locale.ROOT, " %4d%s", best, end.getBlockState(new BlockPos(px, best - 1, pz)).is(Blocks.SCULK) ? "s" : ""));
            }
            out.append('\n');
        }
        return out.toString();
    }

    /** Moves the game's clock on so that the breath of the fallen dragon by the camera is {@code tick} ticks into its run. */
    static void breath(ServerLevel level, int tick) {
        ClusterLattice l = EndLattice.get(level.getServer());
        for (ServerPlayer p : level.players()) {
            Dragonfall.Site site = DragonfallSource.at(l, p.getBlockX(), p.getBlockZ(), 24);
            if (site == null) continue;
            var data = level.getServer().getWorldData().overworldData();
            long now = data.getGameTime();
            data.setGameTime(now + Math.floorMod(tick - BoneBreath.phase(site, now), (long) BoneShoalsConfig.breathTicks()));
            return;
        }
        throw new IllegalStateException("no fallen dragon here");
    }

    /** A charge from the sculk at {@code from} to the sunk ring nearest it, as a footstep there would send. */
    static void charge(ServerLevel level, BlockPos from) {
        SunkRing.Site ring = SunkRing.nearest(EndLattice.get(level.getServer()), from.getX(), from.getZ(), 72);
        if (ring == null || !HushCharge.send(level, from, ring.heart())) throw new IllegalStateException("no charge runs from " + from);
    }
}
