package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.command.Locate.Found;
import io.github.rowena151.endoverhaul.command.Locate.Reach;
import io.github.rowena151.endoverhaul.command.LocateStructures.Dim;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyAerie;
import io.github.rowena151.endoverhaul.skylayer.SkyGreat;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyObservatory;
import io.github.rowena151.endoverhaul.skylayer.SkyRuins;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;

/** {@code /endoverhaul locate aerie}, {@code observatory} and {@code skyruin}: the nearest Elder Aeries (the High Roosts' dungeons), Starward Observatories (the Halos') and ruins of the Starward Shoals. Pure layout maths, like {@link LocateDomains}. */
final class LocateSky {
    private LocateSky() {}

    static int aeries(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ClusterLattice lattice = EndLattice.get(src.getServer());
        int e = lattice.settings().endScale();
        BlockPos origin = Locate.originIn(src, Dim.END);
        int n = count < 0 ? LocateConfig.defaultCount() : count;
        int cells = (int) Math.ceil(reach.blocks() / (double) e / Math.max(1, lattice.settings().clusterSpacing())) + 1;
        List<Found> found = new ArrayList<>();
        if (SkyConfig.islands())
            for (var cl : lattice.clustersAround(origin.getX() / (double) e, origin.getZ() / (double) e, cells)) {
                SkyAerie.Aerie a = SkyLayout.roost(lattice, SkyConfig.layout(), cl).aerie();
                if (a == null) continue;
                double dist = Math.hypot(a.x() - origin.getX(), a.z() - origin.getZ());
                if (dist > reach.blocks()) continue;
                int[] d = a.door();
                String form = a.form().name().toLowerCase(Locale.ROOT).replace('_', ' ');
                found.add(new Found("Elder Aerie (" + form + ")", "The way in is at y " + (d[1] + 1), null, new BlockPos(d[0], d[1] + 1, d[2]), true, dist,
                        "/execute in minecraft:the_end run tp @s " + d[0] + " " + (d[1] + 1) + " " + d[2]));
            }
        return send(src, "Nearest Elder Aeries in the End's sky", origin, reach, found, "/endoverhaul locate aerie", n);
    }

    static int observatories(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ClusterLattice lattice = EndLattice.get(src.getServer());
        SkyLayout.Params p = SkyConfig.layout();
        BlockPos origin = Locate.originIn(src, Dim.END);
        int n = count < 0 ? LocateConfig.defaultCount() : count, cells = Math.min(40, reach.blocks() / p.haloCell() + 1);
        int ci = Math.floorDiv(origin.getX(), p.haloCell()), cj = Math.floorDiv(origin.getZ(), p.haloCell());
        List<Found> found = new ArrayList<>();
        if (SkyConfig.islands())
            for (int i = ci - cells; i <= ci + cells; i++)
                for (int j = cj - cells; j <= cj + cells; j++) {
                    SkyLayout.Halo h = SkyLayout.halo(lattice, p, i, j);
                    SkyObservatory.Observatory o = h == null ? null : SkyObservatory.at(p.observatory(), h);
                    if (o == null) continue;
                    double dist = Math.hypot(o.x() - origin.getX(), o.z() - origin.getZ());
                    if (dist > reach.blocks()) continue;
                    int[] d = o.door();
                    found.add(new Found("Starward Observatory", "Its stair leaves the Halo's spoke at y " + (d[1] + 1), null, new BlockPos(d[0], d[1] + 1, d[2]), true, dist,
                            "/execute in minecraft:the_end run tp @s " + d[0] + " " + (d[1] + 1) + " " + d[2]));
                }
        return send(src, "Nearest Starward Observatories in the End's sky", origin, reach, found, "/endoverhaul locate observatory", n);
    }

    static int greatShoals(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ClusterLattice lattice = EndLattice.get(src.getServer());
        SkyLayout.Params p = SkyConfig.layout();
        BlockPos origin = Locate.originIn(src, Dim.END);
        int cell = p.great().cell(), n = count < 0 ? LocateConfig.defaultCount() : count, cells = Math.min(40, reach.blocks() / cell + 1);
        int ci = Math.floorDiv(origin.getX(), cell), cj = Math.floorDiv(origin.getZ(), cell);
        List<Found> found = new ArrayList<>();
        if (SkyConfig.islands())
            for (int i = ci - cells; i <= ci + cells; i++)
                for (int j = cj - cells; j <= cj + cells; j++) {
                    SkyGreat.Great g = SkyGreat.great(lattice, p, i, j);
                    if (g == null) continue;
                    int[] d = g.flat();
                    double dist = Math.hypot(d[0] - origin.getX(), d[2] - origin.getZ());
                    if (dist > reach.blocks()) continue;
                    found.add(new Found("Great Shoal", "Its back is at y " + (d[1] + 1) + ", its cave opens under the nose at y " + (g.floor() + 1), null, new BlockPos(d[0], d[1] + 1, d[2]), true, dist,
                            "/execute in minecraft:the_end run tp @s " + d[0] + " " + (d[1] + 1) + " " + d[2]));
                }
        return send(src, "Nearest Great Shoals in the End's sky", origin, reach, found, "/endoverhaul locate greatshoal", n);
    }

    static int ruins(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ClusterLattice lattice = EndLattice.get(src.getServer());
        SkyLayout.Params p = SkyConfig.layout();
        BlockPos origin = Locate.originIn(src, Dim.END);
        // ring by ring, and no further out than it takes to know the nearest ones
        int n = count < 0 ? LocateConfig.defaultCount() : count, cells = Math.min(40, reach.blocks() / p.shoalCell() + 1);
        int ci = Math.floorDiv(origin.getX(), p.shoalCell()), cj = Math.floorDiv(origin.getZ(), p.shoalCell());
        List<Found> found = new ArrayList<>();
        if (SkyConfig.islands())
            for (int ring = 0; ring <= cells; ring++) {
                double sure = (ring - 1) * (double) p.shoalCell(); // every ruin nearer than this has been seen
                if (found.stream().filter(f -> f.distance() <= sure).count() >= n) break;
                for (int k = 0; k < (2 * ring + 1) * (2 * ring + 1); k++) {
                    int di = k % (2 * ring + 1) - ring, dj = k / (2 * ring + 1) - ring;
                    if (Math.max(Math.abs(di), Math.abs(dj)) != ring) continue;
                    SkyRuins.Ruin r = SkyRuins.ruin(lattice, p, ci + di, cj + dj);
                    if (r == null) continue;
                    double dist = Math.hypot(r.x() - origin.getX(), r.z() - origin.getZ());
                    if (dist > reach.blocks()) continue;
                    int[] d = r.door();
                    found.add(new Found(switch (r.kind()) {
                        case TORN_TOWER -> "Torn Tower";
                        case SLIPPED_MOORING -> "Slipped Mooring";
                        case STRANDED_SHIP -> "Stranded Ship";
                    }, "Its ground is at y " + d[1], null, new BlockPos(d[0], d[1] + 1, d[2]), true, dist,
                            "/execute in minecraft:the_end run tp @s " + d[0] + " " + (d[1] + 1) + " " + d[2]));
                }
            }
        return send(src, "Nearest ruins in the End's sky", origin, reach, found, "/endoverhaul locate skyruin", n);
    }

    private static int send(CommandSourceStack src, String title, BlockPos origin, Reach reach, List<Found> found, String again, int n) {
        found.sort(Comparator.comparingDouble(Found::distance));
        List<Found> near = found.subList(0, Math.min(n, found.size()));
        Locate.send(src, title, Locate.from(src, Dim.END, origin), reach, false, origin, near, again, n);
        return near.size();
    }
}
