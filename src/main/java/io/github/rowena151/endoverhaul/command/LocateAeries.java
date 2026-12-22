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
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;

/** {@code /endoverhaul locate aerie}: the nearest Elder Aeries, the dungeons in the High Roosts. Pure layout maths, like {@link LocateDomains}. */
final class LocateAeries {
    private LocateAeries() {}

    static int run(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException {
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
        found.sort(Comparator.comparingDouble(Found::distance));
        List<Found> near = found.subList(0, Math.min(n, found.size()));
        Locate.send(src, "Nearest Elder Aeries in the End's sky", Locate.from(src, Dim.END, origin), reach, false, origin, near, "/endoverhaul locate aerie", n);
        return near.size();
    }
}
