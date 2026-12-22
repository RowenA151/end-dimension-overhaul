package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.dragon.Roost;
import io.github.rowena151.endoverhaul.weather.DomainWeather;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Dev-only stops for a domain's storm at its dragon's death and return ({@code scripts/tour.sh dsky-break}): whole over the
 * Eyrie, the hole opening overhead, its torn edge passing, the scraps it leaves, then the storm closing in again.
 */
final class DomainSkyTour {
    private DomainSkyTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ClusterLattice l = EndLattice.get(server);
        Cluster c = l.cluster(0, 0);
        int[] perch = DragonArena.perch(c, l.settings().endScale(), EndOverhaulConfig.perchOffset());
        String set = "endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " ";
        String low = END + "tp @s " + (perch[0] - 60) + " 100 " + (perch[1] - 60) + " -45 -35", high = END + "tp @s " + (perch[0] - 60) + " 235 " + (perch[1] - 60) + " -45 15";
        sink.add("dsky-break-0-whole", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "time set 18000",
                "effect give @s minecraft:night_vision infinite 0 true", set + "active", low), 200, null);
        sink.add("dsky-break-0-whole-above", List.of(high), 60, null);
        sink.add("dsky-break-1-open", List.of(set + "slain", low), 160, null);
        sink.add("dsky-break-2-wider", List.of(), 120, null);
        sink.add("dsky-break-3-above", List.of(high), 60, null);
        sink.add("dsky-break-4-scraps", List.of(low), 1000, null);
        sink.add("dsky-break-5-scraps-above", List.of(high), 1000, null);
        sink.add("dsky-break-6-gather", List.of(set + "active", high), 1700, null);
        sink.add("dsky-break-7-closing", List.of(low), 420, null);
        sink.add("dsky-break-8-whole", List.of(), 700, null);
    }

    /** A Dragon Storm on the ground ({@code scripts/tour.sh dsky-storm}): the sky, the wind's dust, and a strike from its first sparks to its flash. */
    static void ground(MinecraftServer server, VisualPassTour.Sink sink) {
        ClusterLattice l = EndLattice.get(server);
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale(), x = c.centerX() * e + 70, z = c.centerZ() * e - 30;
        ServerLevel end = server.getLevel(Level.END);
        String at = END.replace("run ", "") + "positioned " + x + " 0 " + z + " positioned over motion_blocking run tp @s ~ ~2 ~ 90 ";
        Runnable strike = () -> {
            BlockPos hit = Roost.ground(end, x - 14, z);
            if (hit != null) DomainWeather.warnOf(end, hit, end.getGameTime());
        };
        // There first: the stops after it stand on the ground, which has to be loaded to be found.
        sink.add("dsky-storm-near", List.of("gamemode spectator @s", END + "tp @s " + x + " 140 " + z), 100, null);
        sink.add("dsky-storm-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "time set 18000",
                "effect clear @s", "endoverhaul weather " + c.cell().i() + " " + c.cell().j() + " dragon_storm 900", at + "-12"), 500, null);
        for (int i = 1; i <= 3; i++) sink.add("dsky-storm-wind-" + i, List.of(at + "4"), 37, null);
        sink.add("dsky-storm-sky", List.of(at + "-40"), 30, null);
        sink.add("dsky-storm-warn", List.of(at + "0"), 22, strike);
        sink.add("dsky-storm-warn-late", List.of(), 5, null);
        for (int i = 1; i <= 4; i++) sink.add("dsky-storm-hit-" + i, List.of(), 3, null);
        sink.add("dsky-storm-end", List.of("endoverhaul weather " + c.cell().i() + " " + c.cell().j() + " clear"), 5, null);
    }
}
