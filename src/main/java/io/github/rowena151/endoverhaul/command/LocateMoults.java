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
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;

/** {@code /endoverhaul locate moult}: the nearest Moults, where the sky's dragons shed. Pure layout maths, like {@link LocateAeries}. */
final class LocateMoults {
    private LocateMoults() {}

    static int run(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ClusterLattice lattice = EndLattice.get(src.getServer());
        BlockPos origin = Locate.originIn(src, Dim.END);
        int n = count < 0 ? LocateConfig.defaultCount() : count;
        var sky = SkyConfig.layout();
        List<Found> found = new ArrayList<>();
        if (SkyConfig.islands())
            for (SkyMoult.Moult m : SkyMoult.around(lattice, sky, origin.getX(), origin.getZ(), (int) Math.ceil(reach.blocks() / (double) sky.moult().cell()) + 1)) {
                double dist = Math.hypot(m.x() - origin.getX(), m.z() - origin.getZ());
                if (dist > reach.blocks() || found.size() >= n) break;
                int[] seat = m.seats().isEmpty() ? m.tail() : m.seats().get(0);
                found.add(new Found("The Moult", "A dragon's seat is at y " + (seat[1] + 1), null, new BlockPos(seat[0], seat[1] + 1, seat[2]), true, dist,
                        "/execute in minecraft:the_end run tp @s " + seat[0] + " " + (seat[1] + 2) + " " + seat[2]));
            }
        Locate.send(src, "Nearest Moults in the End's sky", Locate.from(src, Dim.END, origin), reach, false, origin, found, "/endoverhaul locate moult", n);
        return found.size();
    }
}
