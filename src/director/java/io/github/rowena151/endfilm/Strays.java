package io.github.rowena151.endfilm;

import io.github.rowena151.endoverhaul.command.LocateDoorways;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModStray;
import io.github.rowena151.endoverhaul.stray.StrayHalls;
import io.github.rowena151.endoverhaul.stray.StrayLayout;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** For stage.py ask: {@code stray} finds the nearest Stray Doorway of each cave (or of one: {@code stray grotto}), makes the hall behind it and says where all of it is. */
final class Strays {
    private Strays() {}

    private static final int REACH = 16_000;

    /** Server thread. */
    static String halls(MinecraftServer server, ServerLevel end, String cave) {
        ClusterLattice lat = EndLattice.get(server);
        Cluster c = lat.cluster(0, 0);
        int e = lat.settings().endScale();
        var places = LocateDoorways.find(CaveBiomeDensity.sites(lat), new BlockPos(c.centerX() * e, 80, c.centerZ() * e), REACH, Integer.MAX_VALUE);
        StringBuilder out = new StringBuilder();
        for (String kind : List.of("grotto", "crystal", "lantern", "heart", "breach")) { // always all, in this order: a hall's place in the Dead Lattice is the order it was made in
            boolean told = kind.contains(cave);
            boolean found = false;
            for (var p : places) {
                if (!p.site().kind().id().contains(kind)) continue;
                BlockPos foot = foot(end, p.pos());
                if (foot == null) continue; // a later piece of the land took it
                Direction face = p.door().face();
                if (told) out.append(kind).append(": doorway in the End ").append(at(foot)).append(", faces ").append(face).append('\n');
                StrayHalls.enter(end, server.getPlayerList().getPlayers().get(0), foot); // makes the hall, takes nobody there
                StrayHalls.Halls all = StrayHalls.halls(server);
                for (int i = 0; i < all.count(); i++) if (told && all.hall(i).door().equals(foot)) out.append(rooms(all.hall(i).plan(), all.middle(i)));
                found = true;
                break;
            }
            if (told && !found) out.append(kind).append(": none within ").append(REACH).append(" blocks\n");
        }
        return out.toString();
    }

    private static BlockPos foot(ServerLevel end, BlockPos near) {
        end.getChunk(near);
        for (int y = near.getY() - 7; y <= near.getY() + 7; y++) if (end.getBlockState(near.atY(y)).is(ModStray.STRAY_DOOR.get())) return near.atY(y);
        return null;
    }

    /** Every platform of a hall in the Dead Lattice: where one's feet are in its middle, its doors, its Trial Core and its vault. */
    private static String rooms(StrayLayout.Plan plan, BlockPos middle) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < plan.rooms().size(); i++) {
            StrayLayout.Room r = plan.rooms().get(i);
            out.append("  ").append(i).append(' ').append(r.kind().name().toLowerCase(Locale.ROOT)).append(": feet at ").append(at(middle.offset(r.x(), r.y() + 1, r.z()))).append(", reaches ").append(r.r());
            if (r.kind() == StrayLayout.Kind.ARENA || r.kind() == StrayLayout.Kind.STORE) {
                int[] v = plan.vault(i);
                out.append(", vault ").append(at(middle.offset(v[0], v[1], v[2])));
            }
            for (StrayLayout.Door d : plan.doors()) if (d.room() == i)
                out.append("; door ").append(at(middle.offset(d.x(), d.y(), d.z()))).append(' ').append(d.to().name().toLowerCase(Locale.ROOT)).append(d.draws() ? " (draws)" : " (still)");
            out.append('\n');
        }
        return out.toString();
    }

    private static String at(BlockPos p) {
        return "[" + p.getX() + ", " + p.getY() + ", " + p.getZ() + "]";
    }
}
