package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.command.Locate.Found;
import io.github.rowena151.endoverhaul.command.Locate.Reach;
import io.github.rowena151.endoverhaul.command.LocateStructures.Dim;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * {@code /endoverhaul locate domain}: the nearest dragon domains (each cluster's Eyrie and its wild nests, young dragons'
 * small domains too), with their state and the life at their centre. Pure lattice maths, so it answers at once however
 * far it looks.
 */
public final class LocateDomains {
    private LocateDomains() {}

    static int run(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerLevel end = Locate.level(src, Dim.END);
        ClusterLattice lattice = EndLattice.get(src.getServer());
        int e = lattice.settings().endScale();
        BlockPos origin = Locate.originIn(src, Dim.END);
        int n = count < 0 ? LocateConfig.defaultCount() : count;
        double owX = origin.getX() / (double) e, owZ = origin.getZ() / (double) e;
        int cells = (int) Math.ceil(reach.blocks() / (double) e / Math.max(16, lattice.settings().clusterSpacing())) + 1;
        record D(Domain dom, int x, int z, double dist) {}
        List<D> all = new ArrayList<>();
        for (var cl : lattice.clustersAround(owX, owZ, cells))
            for (Domain dom : cl.domains()) {
                int x = dom.centerX() * e, z = dom.centerZ() * e;
                double dist = Math.hypot(x - origin.getX(), z - origin.getZ());
                if (dist <= reach.blocks()) all.add(new D(dom, x, z, dist));
            }
        all.sort(Comparator.comparingDouble(D::dist));
        DomainRegistry reg = DomainRegistry.get(src.getServer());
        List<Found> found = new ArrayList<>();
        for (D d : all.subList(0, Math.min(n, all.size()))) {
            var entry = reg.peek(d.dom());
            String state = entry == null ? "active, untouched" : entry.state().id();
            double life = Domains.life(end, d.x(), d.z());
            String kind = d.dom().wild() == 0 ? "Eyrie" : d.dom().wild() > 0 ? "Wild nest " + d.dom().wild() : "Young dragon's domain";
            String name = String.format(Locale.ROOT, "%s %s (%s, life %.2f)", kind, d.dom().cell(), state, life);
            String hover = String.format(Locale.ROOT, "Domain radius %,d blocks\nState: %s", d.dom().radius() * e, state);
            found.add(new Found(name, hover, null, new BlockPos(d.x(), 64, d.z()), false, d.dist(),
                    "/endoverhaul locate goto end " + d.x() + " " + d.z()));
        }
        Locate.send(src, "Nearest dragon domains in the End", Locate.from(src, Dim.END, origin), reach, false, origin, found,
                "/endoverhaul locate domain", n);
        return found.size();
    }
}
