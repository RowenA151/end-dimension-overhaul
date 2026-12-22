package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.command.LocateUndercrofts;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.structure.CityUndercroftPiece;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tour stops for the trial halls under End Cities, prefix {@code st-under}: one of each city state in its own light, from the
 * base floor where the stair goes down, from the foot of it, across the hall to the vault and back, and its corners.
 */
final class StructTourUndercroft {
    private StructTourUndercroft() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, ClusterLattice l, Cluster spawn, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int e = l.settings().endScale();
        Cluster c = l.cluster(spawn.cell().i() + 1, spawn.cell().j() + 1);
        List<CityUndercroftPiece> all = server.submit(() -> LocateUndercrofts.near(end, new BlockPos(c.centerX() * e, 64, c.centerZ() * e), 40)).join();
        sink.add("st-under-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s"), 20, null);
        for (CityState state : CityState.values()) {
            CityUndercroftPiece u = all.stream().filter(x -> x.endoverhaul$cityState() == state).findFirst().orElse(null);
            if (u == null) continue;
            String name = "st-under-" + state.name().toLowerCase(Locale.ROOT);
            EndOverhaul.LOGGER.info("TOUR {}: core {}", name, u.core());
            Vec3 core = u.core().getCenter(), vault = u.vault().getCenter(), foot = u.foot().getCenter();
            Vec3 in = vault.subtract(core).multiply(1, 0, 1).normalize(), side = new Vec3(-in.z, 0, in.x);
            shot(sink, name + "-foot", foot.add(0, 1.1, 0), core.add(0, 0.8, 0), 500);
            Vec3 post = u.post().getCenter();
            shot(sink, name + "-top", post.add(in.scale(-2.6)).add(side.scale(1.2)).add(0, 1.4, 0), post.add(0, -1.2, 0), 80);
            shot(sink, name + "-stair", post.add(in.scale(1)).add(side.scale(1)).add(0, -0.6, 0), post.add(in.scale(-1.2)).add(side.scale(-0.6)).add(0, -4, 0), 60);
            shot(sink, name + "-way-in", core.subtract(in.scale(6.4)).add(0, 1.1, 0), vault.add(0, 0.5, 0), 60);
            shot(sink, name + "-back", vault.add(in.scale(-1.4)).add(0, 1.4, 0), core.add(0, 0.6, 0), 60);
            shot(sink, name + "-corner", core.add(in.scale(6.3)).add(side.scale(6.3)).add(0, 3.6, 0), core.subtract(in.scale(3)).subtract(side.scale(3)), 60);
            shot(sink, name + "-corner2", core.subtract(in.scale(6.3)).add(side.scale(-6.3)).add(0, 3.6, 0), core.add(in.scale(3)).add(side.scale(3)), 60);
            shot(sink, name + "-wall", core.add(side.scale(-3)).add(0, 1.2, 0), core.add(side.scale(8)).add(0, 1.8, 0), 60);
            shot(sink, name + "-vault", vault.add(in.scale(-3)).add(side.scale(1)).add(0, 0.8, 0), vault, 60);
        }
    }

    private static void shot(VisualPassTour.Sink sink, String name, Vec3 eye, Vec3 look, int wait) {
        List<String> go = new ArrayList<>();
        go.add(String.format(Locale.ROOT, "%stp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", END, eye.x, eye.y - 1.62, eye.z, look.x, look.y, look.z));
        sink.add(name, go, wait, null);
    }
}
